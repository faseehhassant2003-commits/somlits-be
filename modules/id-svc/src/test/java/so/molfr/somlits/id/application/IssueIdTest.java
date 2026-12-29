package so.molfr.somlits.id.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    @Test
    void shouldIssueOwnerId() {

        IssueIdRequest request = new IssueIdRequest(
                IdKind.OWNER,
                "07",
                null,
                null,
                "REQ-001",
                "officer-01"
        );

        when(store.findByRequestKey("REQ-001"))
                .thenReturn(Optional.empty());

        when(store.nextSequence(IdKind.OWNER, "07"))
                .thenReturn(1L);
        when(store.saveIssued(any()))
                .thenReturn(true);

        IssueIdResponse response = issueId.issue(request);
        assertEquals(IdKind.OWNER, response.kind());
        assertEquals("SO-07-0000001-1", response.value());
        assertTrue(response.created());

        System.out.println("Generated ID: " + response.value());
    }
    @Test
    void shouldReturnExistingId() {

        IssueIdRequest request = new IssueIdRequest(
                IdKind.OWNER,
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
        IssueIdResponse response = issueId.issue(request);

        assertEquals(IdKind.OWNER, response.kind());
        assertEquals("SO-07-0000001-1", response.value());
        assertFalse(response.created());

        verify(store, never()).nextSequence(any(), any());
        verify(store, never()).saveIssued(any());

        System.out.println("Existing ID: " + response.value());
    }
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

        System.out.println("Error: " + error.getCode());
    }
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

        System.out.println("Country error: " + error.getCode());
    }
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

        System.out.println("Kind error: " + error.getCode());
    }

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

        System.out.println("Missing key error: " + error.getCode());
    }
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

        System.out.println("Missing kind error: " + error.getCode());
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
}
