package so.molfr.somlits.id.application;

import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import so.molfr.somlits.common.annotation.Req;
import so.molfr.somlits.id.domain.IdException;
import so.molfr.somlits.id.api.IdClient;
import so.molfr.somlits.id.domain.IdKind;
import so.molfr.somlits.id.domain.IdScope;
import so.molfr.somlits.id.domain.IssuedId;
import so.molfr.somlits.id.infra.JdbcIdStore;

import java.util.List;
import java.util.concurrent.*;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class IssueIdIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

    @EnableTransactionManagement
    static class Transactions {}

    private static AnnotationConfigApplicationContext context;
    private static JdbcClient jdbc;
    private static IssueId service;
    private static IdClient client;
    private static TransactionTemplate caller;

    @BeforeAll
    static void setUp() {
        context = new AnnotationConfigApplicationContext();
        var pool = new HikariDataSource();
        pool.setJdbcUrl(postgres.getJdbcUrl());
        pool.setUsername(postgres.getUsername());
        pool.setPassword(postgres.getPassword());
        pool.setMaximumPoolSize(20);
        pool.setConnectionTimeout(15000);
        jdbc = JdbcClient.create(pool);
        var manager = new DataSourceTransactionManager(pool);
        caller = new TransactionTemplate(manager);

        // Use the Spring proxy so @Transactional runs just as it does in core-app.
        context.registerBean(HikariDataSource.class, () -> pool);
        context.registerBean(JdbcClient.class, () -> jdbc);
        context.registerBean(DataSourceTransactionManager.class, () -> manager);
        context.register(Transactions.class, JdbcIdStore.class, IssueId.class);
        context.scan(IdClient.class.getPackageName());
        context.refresh();
        service = context.getBean(IssueId.class);
        client = context.getBean(IdClient.class);
        Flyway.configure().dataSource(pool).locations("classpath:db/migration/identity")
                .load().migrate();
    }

    @AfterAll
    static void close() {
        if (context != null) {
            context.close();
        }
    }

    @BeforeEach
    void resetTestDatabase() {
        jdbc.sql("TRUNCATE identity.id_issued, identity.id_sequence").update();
    }

    @Req("TC-UR-002")
    @Test
    void shouldIncrementOwnerSequenceOnlyForNewKeys() {
        var first = service.issue(owner("first"));
        assertEquals("SO-07-0000001-1", first.value()); // TC-UR-001
        assertTrue(first.created());

        var replay = service.issue(owner("first")); // TC-UR-004
        assertFalse(replay.created());
        assertEquals(first.value(), replay.value());
        assertEquals(1L, issuedCount());

        var second = service.issue(owner("second"));
        assertEquals("SO-07-0000002-9", second.value());
        assertTrue(second.created());
        assertEquals(2L, issuedCount());
    }

    @Req("TC-UR-003")
    @Test
    void shouldIssuePinForRegionAndDistrict() {
        var scope = new IdScope("07", "03", null);
        String pin = client.issue(IdKind.PIN, scope, "pin-1", "officer-01");

        assertEquals("0703000018", pin);
        assertTrue(client.isValid(IdKind.PIN, pin));
        assertFalse(client.isValid(IdKind.PIN, "0703004126"));
        assertEquals(pin, client.issue(IdKind.PIN, scope, "pin-1", "officer-01"));
        assertEquals("0703", jdbc.sql("SELECT scope FROM identity.id_issued").query(String.class).single());
    }

    @Req("FR-UR-11")
    @Test
    void shouldKeepOwnerCountersSeparateByRegion() {
        service.issue(owner("first"));
        var other = new IssueIdRequest(IdKind.OWNER, "08", null, null, "second", "officer-01");
        service.issue(other);
        assertEquals(List.of(1L, 1L), jdbc.sql("SELECT seq FROM identity.id_issued").query(Long.class).list());
    }

    @Req("FR-UR-18")
    @Test
    void shouldPreserveFirstRecordOnDuplicateInsert() {
        var store = context.getBean(JdbcIdStore.class);
        var first = new IssuedId("SO-07-0000001-1", IdKind.OWNER, "07", 1L, "same", "officer-01");
        var second = new IssuedId("SO-07-0000002-9", IdKind.OWNER, "07", 2L, "same", "officer-01");

        assertTrue(store.findByRequestKey("same").isEmpty());
        assertTrue(store.saveIssued(first));
        assertFalse(store.saveIssued(second));
        assertEquals(first, store.findByRequestKey("same").orElseThrow());
    }


    @Req("TC-UR-016")
    @Test
    void shouldKeepTabletCounterAtLimit() {
        jdbc.sql("""
                INSERT INTO identity.id_sequence (id_type, scope, last_value)
                VALUES ('TABLET', 'ALL', 9999)
                """).update();
        var request = new IssueIdRequest(IdKind.TABLET, null, null, null, "tablet-1", "officer-01");

        IdException error = assertThrows(IdException.class, () -> service.issue(request));

        assertEquals("SEQUENCE_FULL", error.getCode());
        assertEquals(9999L, jdbc.sql("""
                SELECT last_value FROM identity.id_sequence WHERE id_type='TABLET' AND scope='ALL'
                """).query(Long.class).single());
        assertEquals(0L, issuedCount());
    }

    @Req("TC-UR-018")
    @Test
    void shouldRollBackWithCaller() {
        caller.executeWithoutResult(status -> {
            var scope = new IdScope("07", null, null);
            assertEquals("SO-07-0000001-1", client.issue(IdKind.OWNER, scope, "rollback", "officer-01"));
            assertEquals(1L, issuedCount());
            status.setRollbackOnly();
        });

        assertEquals(0L, issuedCount());
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM identity.id_sequence").query(Long.class).single());
    }

    @Req("TC-UR-006")
    @Test
    void shouldIssueOneHundredDistinctOwnerIds() throws Exception {
        var results = issueTogether(100, false);

        assertTrue(results.stream().allMatch(IssueIdResponse::created));
        assertEquals(100L, results.stream().map(IssueIdResponse::value).distinct().count());
        var sequences = jdbc.sql("""
                SELECT seq FROM identity.id_issued WHERE id_type='OWNER' AND scope='07' ORDER BY seq
                """).query(Long.class).list();
        assertEquals(LongStream.rangeClosed(1, 100).boxed().toList(), sequences);
    }

    @Req("TC-UR-007")
    @Test
    void shouldIssueOnlyOneIdForTwentyConcurrentRetries() throws Exception {
        var results = issueTogether(20, true);

        assertEquals(1L, results.stream().filter(IssueIdResponse::created).count());
        assertEquals(1L, issuedCount());
        String saved = jdbc.sql("SELECT id_value FROM identity.id_issued WHERE request_key='shared'")
                .query(String.class).single();
        results.forEach(result -> assertEquals(saved, result.value()));
    }

    private long issuedCount() {
        return jdbc.sql("SELECT count(*) FROM identity.id_issued").query(Long.class).single();
    }

    private static IssueIdRequest owner(String key) {
        return new IssueIdRequest(IdKind.OWNER, "07", null, null, key, "officer-01");
    }

    private List<IssueIdResponse> issueTogether(int count, boolean sameKey) throws Exception {
        var start = new CyclicBarrier(count);
        var tasks = new java.util.ArrayList<Callable<IssueIdResponse>>();
        for (int i = 0; i < count; i++) {
            var request = owner(sameKey ? "shared" : "owner-" + i);
            tasks.add(() -> {
                start.await(15, TimeUnit.SECONDS);
                return service.issue(request);
            });
        }

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var results = new java.util.ArrayList<IssueIdResponse>();
            for (var future : executor.invokeAll(tasks, 60, TimeUnit.SECONDS)) {
                results.add(future.get());
            }
            return results;
        }
    }
}
