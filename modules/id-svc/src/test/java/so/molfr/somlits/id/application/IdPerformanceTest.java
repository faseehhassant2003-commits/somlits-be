package so.molfr.somlits.id.application;

import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.testcontainers.containers.PostgreSQLContainer;
import so.molfr.somlits.common.annotation.Req;
import so.molfr.somlits.id.api.IdClient;
import so.molfr.somlits.id.domain.IdKind;
import so.molfr.somlits.id.domain.IdScope;
import so.molfr.somlits.id.infra.JdbcIdStore;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

// Opt in with -Did.performance=true. Measures sequential Java calls including commit, without HTTP.
@EnabledIfSystemProperty(named = "id.performance", matches = "true")
class IdPerformanceTest {
    private static final int CALLS = 100;
    private static final long LIMIT_NS = TimeUnit.MILLISECONDS.toNanos(200);

    @EnableTransactionManagement
    static class Transactions {}

    @Test
    @Req("PRD-01-11")
    void atLeast95Of100OwnerIdsShouldTakeUnder200ms() {
        try (var postgres = new PostgreSQLContainer<>("postgres:17");
             var pool = new HikariDataSource();
             var context = new AnnotationConfigApplicationContext()) {
            postgres.start();
            pool.setJdbcUrl(postgres.getJdbcUrl());
            pool.setUsername(postgres.getUsername());
            pool.setPassword(postgres.getPassword());
            Flyway.configure().dataSource(pool).locations("classpath:db/migration/identity")
                    .load().migrate();

            JdbcClient jdbc = JdbcClient.create(pool);
            context.registerBean(JdbcClient.class, () -> jdbc);
            context.registerBean(DataSourceTransactionManager.class,
                    () -> new DataSourceTransactionManager(pool));
            context.register(Transactions.class, JdbcIdStore.class, IssueId.class);
            context.scan(IdClient.class.getPackageName());
            context.refresh();
            IdClient client = context.getBean(IdClient.class);

            // Warm up the JVM and connections without advancing region 07.
            for (int i = 0; i < 10; i++) {
                client.issue(IdKind.OWNER, new IdScope("08", null, null), "warmup-" + i, "test");
            }
            measure(client, jdbc);
        }
    }

    private void measure(IdClient client, JdbcClient jdbc) {
        var scope = new IdScope("07", null, null);
        var ids = new HashSet<String>();
        long[] times = new long[CALLS];
        int underLimit = 0;
        for (int i = 0; i < CALLS; i++) {
            String key = "performance-" + i;
            long start = System.nanoTime();
            String value = client.issue(IdKind.OWNER, scope, key, "test");
            times[i] = System.nanoTime() - start;

            if (times[i] < LIMIT_NS) {
                underLimit++;
            }
            assertTrue(client.isValid(IdKind.OWNER, value), "Invalid ID for " + key);
            assertTrue(ids.add(value), "Duplicate ID for " + key);
        }

        long rows = jdbc.sql("SELECT COUNT(*) FROM identity.id_issued WHERE id_type = 'OWNER' AND scope = '07'")
                .query(Long.class).single();
        assertEquals(CALLS, rows);
        Arrays.sort(times);
        double average = Arrays.stream(times).average().orElseThrow();
        System.out.printf(Locale.ROOT,
                "ID_PERF calls=%d under200ms=%d unique=%d rows=%d minMs=%.3f avgMs=%.3f p95Ms=%.3f maxMs=%.3f%n",
                CALLS, underLimit, ids.size(), rows, times[0] / 1e6, average / 1e6,
                times[94] / 1e6, times[CALLS - 1] / 1e6);
        assertTrue(underLimit >= 95, "Only " + underLimit + " of 100 calls finished under 200 ms");
    }
}
