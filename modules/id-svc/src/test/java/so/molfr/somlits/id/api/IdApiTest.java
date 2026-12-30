package so.molfr.somlits.id.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import so.molfr.somlits.common.annotation.Req;
import so.molfr.somlits.id.application.IssueId;
import so.molfr.somlits.id.domain.IdKind;
import so.molfr.somlits.id.domain.IdStore;
import so.molfr.somlits.id.domain.IssuedId;

import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class IdApiTest {

    private IdStore store;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        store = mock(IdStore.class);
        IssueId service = new IssueId(store);
        IdController controller = new IdController(service, new LocalIdClient(service));
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new IdExceptionHandler())
                .build();
    }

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
        IssuedId saved = new IssuedId("SO-07-0000001-1", IdKind.OWNER, "07", 1L, "first", "core-app");
        when(store.findByRequestKey("first"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(saved));
        when(store.nextSequence(IdKind.OWNER, "07")).thenReturn(1L, 2L);
        when(store.saveIssued(any())).thenReturn(true);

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

        verify(store).nextSequence(IdKind.OWNER, "07");
        verify(store).saveIssued(saved);

        issue("second", owner)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.value").value("SO-07-0000002-9"));
    }

    @Test
    @Req("TC-UR-005")
    void shouldRejectKeyUsedInAnotherRegion() throws Exception {
        IssuedId saved = new IssuedId("SO-07-0000001-1", IdKind.OWNER, "07", 1L, "first", "core-app");
        when(store.findByRequestKey("first")).thenReturn(Optional.of(saved));

        issue("first", "{\"kind\":\"OWNER\",\"region\":\"08\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.code").value("KEY_REUSED"));
    }

    @Test
    @Req("TC-UR-016")
    void shouldReportFullCounter() throws Exception {
        when(store.nextSequence(IdKind.TABLET, "ALL")).thenReturn(10000L);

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
            "key| {\"kind\":\"TABLET\",\"region\":\"7\"} | BAD_SCOPE",
            "key| {\"kind\":\"OWNER\",\"region\":\"07\",\"country\":\"in\"} | BAD_SCOPE",
            "key| {\"kind\":\"OWNER\",\"region\":\"07\",\"district\":\"3\"} | BAD_SCOPE",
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
}
