package so.molfr.somlits.id.application;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import so.molfr.somlits.common.annotation.Req;
import so.molfr.somlits.id.domain.IdKind;
import so.molfr.somlits.id.domain.IdStore;
import so.molfr.somlits.id.domain.IssuedId;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(OutputCaptureExtension.class)
class IssuanceLogTest {
    @Req("PRD-01-11")
    @Test
    void logsOnlyCommittedNumbersAndWarnsAboveThreshold(CapturedOutput output) {
        IdStore store = mock(IdStore.class);
        IssueId service = new IssueId(store);
        when(store.nextSequence(IdKind.TABLET, "ALL")).thenReturn(8999L, 9000L, 9001L);
        when(store.saveIssued(any())).thenReturn(true);
        try (var context = MDC.putCloseable("correlationId", "test-trace")) {
            issue(service, "private-key-a", true);
            assertFalse(output.getAll().contains("Counter above 90%"));
            issue(service, "private-key-b", true);
            assertTrue(output.getAll().contains(
                    "Issued kind=TABLET scope=ALL number=TAB-9000 correlationId=test-trace"));
            assertTrue(output.getAll().contains("Counter above 90% kind=TABLET scope=ALL sequence=9000"));
            issue(service, "private-key-c", false);
            assertFalse(output.getAll().contains("TAB-9001"));
            assertFalse(output.getAll().contains("private-key"));
            assertFalse(output.getAll().contains("private-issuer"));
        }
    }

    @Req("PRD-01-11")
    @Test
    void replayDoesNotLogAnotherIssuance(CapturedOutput output) {
        IdStore store = mock(IdStore.class);
        when(store.findByRequestKey("retry")).thenReturn(Optional.of(
                new IssuedId("TAB-9000", IdKind.TABLET, "ALL", 9000L, "retry", "staff")));
        issue(new IssueId(store), "retry", true);
        assertFalse(output.getAll().contains("Issued kind=TABLET"));
        assertFalse(output.getAll().contains("Counter above 90%"));
    }

    @Req("PRD-01-11")
    @Test
    void generatesFallbackWhenCorrelationIdIsBlank(CapturedOutput output) {
        IdStore store = mock(IdStore.class);
        when(store.nextSequence(IdKind.TABLET, "ALL")).thenReturn(1L);
        when(store.saveIssued(any())).thenReturn(true);
        try (var context = MDC.putCloseable("correlationId", " ")) {
            issue(new IssueId(store), "test-key", true);
            assertTrue(output.getAll().lines().anyMatch(line ->
                    line.matches(".*number=TAB-0001 correlationId=[0-9a-f-]{36}.*")));
        }
    }

    // Simulate Spring callbacks. Real database rollback is tested separately.
    private void issue(IssueId service, String key, boolean commit) {
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.issue(new IssueIdRequest(IdKind.TABLET, null, null, null, key, "private-issuer"));
            if (commit) {
                TransactionSynchronizationManager.getSynchronizations()
                        .forEach(callback -> callback.afterCommit());
            }
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
