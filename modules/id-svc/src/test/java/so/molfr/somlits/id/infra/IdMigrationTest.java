package so.molfr.somlits.id.infra;
import org.junit.jupiter.api.Test;
import org.flywaydb.core.Flyway;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import static org.junit.jupiter.api.Assertions.assertTrue;
@Testcontainers
class IdMigrationTest {
    @Container
    static final PostgreSQLContainer<?>postgres =
            new PostgreSQLContainer<>("postgres:17");
    @Test
    void shouldCreateIdTables() throws SQLException {
        Flyway.configure()
                .dataSource(
                        postgres.getJdbcUrl(),
                        postgres.getUsername(),
                        postgres.getPassword()
                )
                .locations("classpath:db/migration/identity")
                .load()
                .migrate();
        try (Connection connection = DriverManager.getConnection(
                postgres.getJdbcUrl(),
                postgres.getUsername(),
                postgres.getPassword())) {

            var metadata = connection.getMetaData();

            try (var sequence = metadata.getTables(
                    null,"identity", "id\\_sequence", new String[]{"TABLE"})) {
                assertTrue(sequence.next());
            }

            try (var issued = metadata.getTables(
                    null,"identity", "id\\_issued", new String[]{"TABLE"})) {
                assertTrue(issued.next());
            }
        }
    }
}