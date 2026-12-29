package so.molfr.somlits.id.application;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import so.molfr.somlits.common.annotation.Req;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import so.molfr.somlits.id.domain.IdKind;
import so.molfr.somlits.id.domain.IdStore;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import so.molfr.somlits.id.domain.IssuedId;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import so.molfr.somlits.id.domain.IdException;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.Mockito.verifyNoInteractions;

class IssueIdTest {

    private IdStore store;
    private IssueId issueId;

    @BeforeEach
    void setUp() {
        store = mock(IdStore.class);
        issueId = new IssueId(store);
    }
    @Req("TC-UR-005")
    @Test
    void shouldRejectSameKeyWithDifferentRegion() {

        IssueIdRequest request = new IssueIdRequest(
                IdKind.OWNER,
                "08",
                null,
                null,
                "REQ-001",
                "officer-01"
        );

        IssuedId existing = new IssuedId(
                "SO-07-0000001-1",
                IdKind.OWNER,
                "07",
                1L,
                "REQ-001",
                "officer-01"
        );

        when(store.findByRequestKey("REQ-001"))
                .thenReturn(Optional.of(existing));

        IdException error = assertThrows(
                IdException.class,
                () -> issueId.issue(request)
        );

        assertEquals("KEY_REUSED", error.getCode());

        verify(store, never()).nextSequence(any(), any());
        verify(store, never()).saveIssued(any());
    }
    @Req("FR-UR-18")
    @Test
    void shouldRejectSameKeyWithDifferentCountry() {

        IssueIdRequest request = new IssueIdRequest(
                IdKind.IMPORT_AUTHORITY,
                null,
                null,
                "IN",
                "REQ-001",
                "officer-01"
        );

        IssuedId existing = new IssuedId(
                "IA-0001-KE",
                IdKind.IMPORT_AUTHORITY,
                "ALL",
                1L,
                "REQ-001",
                "officer-01"
        );

        when(store.findByRequestKey("REQ-001"))
                .thenReturn(Optional.of(existing));

        IdException error = assertThrows(
                IdException.class,
                () -> issueId.issue(request)
        );

        assertEquals("KEY_REUSED", error.getCode());

        verify(store, never()).nextSequence(any(), any());
        verify(store, never()).saveIssued(any());
    }
    @Req("FR-UR-18")
    @Test
    void shouldRejectSameKeyWithDifferentKind() {

        IssueIdRequest request = new IssueIdRequest(
                IdKind.KEEPER,
                "07",
                null,
                null,
                "REQ-001",
                "officer-01"
        );

        IssuedId existing = new IssuedId(
                "SO-07-0000001-1",
                IdKind.OWNER,
                "07",
                1L,
                "REQ-001",
                "officer-01"
        );

        when(store.findByRequestKey("REQ-001"))
                .thenReturn(Optional.of(existing));

        IdException error = assertThrows(
                IdException.class,
                () -> issueId.issue(request)
        );

        assertEquals("KEY_REUSED", error.getCode());

        verify(store, never()).nextSequence(any(), any());
        verify(store, never()).saveIssued(any());
    }

    @Req("PRD-01-9.2")
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectMissingRequestKey(String requestKey) {

        IssueIdRequest request = new IssueIdRequest(
                IdKind.OWNER,
                "07",
                null,
                null,
                requestKey,
                "officer-01"
        );

        IdException error = assertThrows(
                IdException.class,
                () -> issueId.issue(request)
        );

        assertEquals("MISSING_KEY", error.getCode());

        verifyNoInteractions(store);
    }
    @Req("PRD-01-9.2")
    @Test
    void shouldRejectMissingKind() {

        IssueIdRequest request = new IssueIdRequest(
                null,
                "07",
                null,
                null,
                "REQ-001",
                "officer-01"
        );

        IdException error = assertThrows(
                IdException.class,
                () -> issueId.issue(request)
        );

        assertEquals("UNKNOWN_KIND", error.getCode());

        verifyNoInteractions(store);
    }

    @Req("TC-UR-014")
    @ParameterizedTest
    @EnumSource(value = IdKind.class, names = {"ANIMAL", "TMP"})
    void shouldRejectNonIssuableKinds(IdKind kind) {
        var request = new IssueIdRequest(kind, null, null, null, "REQ-001", "officer-01");

        IdException error = assertThrows(IdException.class, () -> issueId.issue(request));

        assertEquals("NOT_ISSUABLE", error.getCode());
        verifyNoInteractions(store);
    }

    @Req("TC-UR-015")
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "7")
    void shouldRejectInvalidOwnerRegion(String region) {
        var request = new IssueIdRequest(IdKind.OWNER, region, null, null, "REQ-001", "officer-01");

        IdException error = assertThrows(IdException.class, () -> issueId.issue(request));

        assertEquals("BAD_SCOPE", error.getCode());
        verifyNoInteractions(store);
    }

    @Req("TC-UR-017")
    @Test
    void shouldIssuePermitUsingMogadishuYear() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-31T22:00:00Z"), ZoneOffset.UTC);
        var service = new IssueId(store, clock);
        var request = new IssueIdRequest(IdKind.PERMIT, "07", null, null, "REQ-001", "officer-01");
        when(store.findByRequestKey("REQ-001")).thenReturn(Optional.empty());
        when(store.nextSequence(IdKind.PERMIT, "07-2027")).thenReturn(1L);
        when(store.saveIssued(any())).thenReturn(true);

        IssueIdResponse response = service.issue(request);

        assertEquals("MP-07-2027-000001", response.value());
        assertTrue(response.created());
        verify(store).nextSequence(IdKind.PERMIT, "07-2027");
    }

    @Req("FR-UR-18")
    @ParameterizedTest
    @CsvSource({
            "PERMIT,      07,   , 07-2026, MP-07-2026-000001",
            "EXPORT_CERT,   , KE, KE-2026, SO-KE-2026-000001",
            "TRANSFER,      ,   , 2026,    TR-26-000001",
            "CONSIGNMENT,   ,   , 2026,    CNS-2026-000001"
    })
    void shouldReturnSameIdAfterYearChange(IdKind kind, String region, String country,
                                           String oldScope, String originalId) {
        Clock clock = Clock.fixed(Instant.parse("2027-01-01T01:00:00Z"), ZoneOffset.UTC);
        IssueId service = new IssueId(store, clock);
        var request = new IssueIdRequest(kind, region, null, country, "REQ-001", "officer-01");
        var existing = new IssuedId(originalId, kind, oldScope, 1L, "REQ-001", "officer-01");
        when(store.findByRequestKey("REQ-001")).thenReturn(Optional.of(existing));

        IssueIdResponse response = service.issue(request);

        assertEquals(originalId, response.value());
        assertFalse(response.created());
        verify(store, never()).nextSequence(any(), any());
        verify(store, never()).saveIssued(any());
    }

    @Req("TC-UR-005")
    @ParameterizedTest
    @CsvSource({
            "PERMIT,      08,   , 07-2026, MP-07-2026-000001",
            "EXPORT_CERT,   , IN, KE-2026, SO-KE-2026-000001"
    })
    void shouldRejectChangedScopeAfterYearChange(IdKind kind, String region, String country,
                                                String oldScope, String originalId) {
        Clock clock = Clock.fixed(Instant.parse("2027-01-01T01:00:00Z"), ZoneOffset.UTC);
        IssueId service = new IssueId(store, clock);
        var request = new IssueIdRequest(kind, region, null, country, "REQ-001", "officer-01");
        var existing = new IssuedId(originalId, kind, oldScope, 1L, "REQ-001", "officer-01");
        when(store.findByRequestKey("REQ-001")).thenReturn(Optional.of(existing));

        IdException error = assertThrows(IdException.class, () -> service.issue(request));

        assertEquals("KEY_REUSED", error.getCode());
        verify(store, never()).nextSequence(any(), any());
        verify(store, never()).saveIssued(any());
    }
}
