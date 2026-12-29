package so.molfr.somlits.id.infra;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import org.junit.jupiter.api.Test;
import so.molfr.somlits.id.domain.IdKind;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;

import so.molfr.somlits.id.domain.IssuedId;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.concurrent.Executors;
import java.util.Set;

@Testcontainers
class JdbcIdStoreTest {
    private static JdbcClient jdbcClient;
    private static JdbcIdStore store;

    @BeforeAll
    static void setUp() {
        var dataSource = new DriverManagerDataSource(
                postgres.getJdbcUrl(),
                postgres.getUsername(),
                postgres.getPassword()
        );
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration/identity")
                .load()
                .migrate();

        jdbcClient = JdbcClient.create(dataSource);
        store = new JdbcIdStore(jdbcClient);
    }
    @BeforeEach
    void cleanDatabase() {
        jdbcClient.sql("""
            TRUNCATE TABLE identity.id_issued,
                           identity.id_sequence
            """).update();
    }
    @Test
    void shouldStartSequenceFromOne() {

        long sequence = store.nextSequence(IdKind.OWNER, "07");
        System.out.println("First sequence: " + sequence);
        assertEquals(1L, sequence);
    }
    @Test
    void shouldIncrementSequence() {

        long first = store.nextSequence(IdKind.OWNER, "07");
        long second = store.nextSequence(IdKind.OWNER, "07");
        System.out.println("First sequence: " + first);
        System.out.println("Second sequence: " + second);

        assertEquals(1L, first);
        assertEquals(2L, second);
    }
    @Test
    void shouldKeepSeparateCountersForDifferentRegions() {
        long region07 = store.nextSequence(IdKind.OWNER, "07");
        long region08 = store.nextSequence(IdKind.OWNER, "08");
        System.out.println("Region 07 sequence: " + region07);
        System.out.println("Region 08 sequence: " + region08);
        assertEquals(1L, region07);
        assertEquals(1L, region08);
    }
    @Test
    void shouldSaveAndRetrieveIssuedId() {
        IssuedId issuedId = new IssuedId(
                "TEST-001",
                IdKind.OWNER,
                "07",
                1L,
                "REQ-001",
                "admin"
        );
        boolean saved = store.saveIssued(issuedId);
        assertTrue(saved);
        var result = store.findByRequestKey("REQ-001");
        assertTrue(result.isPresent());
        assertEquals(issuedId, result.get());
    }
    @Test
    void shouldReturnEmptyForUnknownRequestKey() {

        var result = store.findByRequestKey("REQ-999");

        System.out.println("Unknown request key result: " + result);
        assertTrue(result.isEmpty());
    }
    @Test
    void shouldRejectDuplicateRequestKey() {

        IssuedId first = new IssuedId(
                "TEST-001",
                IdKind.OWNER,
                "07",
                1L,
                "REQ-001",
                "admin"
        );

        IssuedId second = new IssuedId(
                "TEST-002",
                IdKind.OWNER,
                "07",
                2L,
                "REQ-001",
                "admin"
        );

        boolean firstSaved = store.saveIssued(first);
        boolean secondSaved = store.saveIssued(second);

        System.out.println("First insertion: " + firstSaved);
        System.out.println("Duplicate insertion: " + secondSaved);

        assertTrue(firstSaved);
        assertFalse(secondSaved);

        assertEquals(first,
                store.findByRequestKey("REQ-001").get());
    }
    @Test
    void shouldGenerateUniqueConcurrentSequences() throws Exception {

        try (var executor = Executors.newFixedThreadPool(2)) {

            var first = executor.submit(
                    () -> store.nextSequence(IdKind.OWNER, "07")
            );

            var second = executor.submit(
                    () -> store.nextSequence(IdKind.OWNER, "07")
            );

            long firstResult = first.get();
            long secondResult = second.get();
            System.out.println("Thread 1 sequence: " + firstResult);
            System.out.println("Thread 2 sequence: " + secondResult);

            assertEquals(
                    Set.of(1L, 2L),
                    Set.of(firstResult, secondResult)
            );
        }
    }
    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:17");
}
