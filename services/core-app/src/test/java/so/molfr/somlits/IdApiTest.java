package so.molfr.somlits;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import so.molfr.somlits.common.annotation.Req;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@Sql(statements = "TRUNCATE identity.id_issued, identity.id_sequence")
class IdApiTest {

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", postgres::getJdbcUrl);
        properties.add("spring.datasource.username", postgres::getUsername);
        properties.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mvc;

    private ResultActions issue(String key, String body) throws Exception {
        var request = post("/v1/ids").contentType(MediaType.APPLICATION_JSON).content(body);
        if (key != null) {
            request.header("Idempotency-Key", key);
        }
        return mvc.perform(request);
    }

    @Test
    @Req("TC-UR-004")
    void shouldCreateOwnerAndReturnSameIdOnRetry() throws Exception {
        String owner = """
                {"kind":"OWNER","region":"07"}
                """;
        issue("first", owner)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("OWNER"))
                .andExpect(jsonPath("$.value").value("SO-07-0000001-1"))
                .andExpect(jsonPath("$.created").doesNotExist());

        issue("first", owner)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.value").value("SO-07-0000001-1"));

        issue("second", owner)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.value").value("SO-07-0000002-9"));
    }

    @Test
    @Req("TC-UR-005")
    void shouldRejectKeyUsedInAnotherRegion() throws Exception {
        issue("first", "{\"kind\":\"OWNER\",\"region\":\"07\"}").andExpect(status().isCreated());
        issue("first", "{\"kind\":\"OWNER\",\"region\":\"08\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.code").value("KEY_REUSED"));
    }

    @Test
    @Req("TC-UR-016")
    @Sql(statements = {
            "TRUNCATE identity.id_issued, identity.id_sequence",
            "INSERT INTO identity.id_sequence (id_type, scope, last_value) VALUES ('TABLET', 'ALL', 9999)"
    })
    void shouldReportFullCounter() throws Exception {
        issue("tablet", "{\"kind\":\"TABLET\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("SEQUENCE_FULL"));
    }

    @Req("PRD-01-9.2")
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "   | {\"kind\":\"TABLET\"} | MISSING_KEY",
            "key| {\"kind\":\"OTHER\"}  | UNKNOWN_KIND",
            "key| {\"kind\":\"ANIMAL\"} | NOT_ISSUABLE",
            "key| {\"kind\":\"OWNER\",\"region\":\"7\"} | BAD_SCOPE"
    })
    void shouldReportBadRequest(String key, String body, String code) throws Exception {
        issue(key, body)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Req("FR-UR-12")
    @ParameterizedTest
    @CsvSource({"SO-07-0045128-9,true", "SO-07-0045218-9,false"})
    void shouldCheckOwnerId(String value, boolean valid) throws Exception {
        mvc.perform(get("/v1/ids/validate").param("kind", "OWNER").param("value", value))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(valid));
    }

    @Test
    @Req("PRD-01-9.2")
    void shouldServeSwaggerAndIdContract() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("/openapi/id-svc.yaml"));
        mvc.perform(get("/openapi/id-svc.yaml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/v1/ids:")))
                .andExpect(content().string(containsString("/v1/ids/validate:")));
    }
}
