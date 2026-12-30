package so.molfr.somlits.id.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import so.molfr.somlits.id.domain.*;

import java.time.Clock;
import java.time.Year;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

@Service
public class IssueId {

    private static final Logger LOG = LoggerFactory.getLogger(IssueId.class);

    private final IdStore store;

    private final Clock clock;

    @Autowired
    public IssueId(IdStore store) {
        this(store, Clock.systemUTC());
    }

    IssueId(IdStore store, Clock clock) {
        this.clock = clock;
        this.store = store;
    }

    @Transactional
    public IssueIdResponse issue(IssueIdRequest request) {
        if (request.requestKey() == null ||
                request.requestKey().isBlank()) {

            throw new IdException(
                    "MISSING_KEY",
                    "Request key is required"
            );
        }

        IdKind kind = request.kind();

        if (kind == null) {
            throw new IdException(
                    "UNKNOWN_KIND",
                    "ID kind is required"
            );
        }

        if (!kind.isIssuable()) {
            throw new IdException(
                    "NOT_ISSUABLE",
                    "ID cannot be issued"
            );
        }
        IdScope scope = new IdScope(
                request.region(),
                request.district(),
                request.country()
        );

        scope.validate(kind);
        int year = Year.now(clock.withZone(ZoneId.of("Africa/Mogadishu"))).getValue();

        String counterScope = scope.counterScope(kind, year);

        Optional<IssuedId> existing =
                store.findByRequestKey(request.requestKey());

        if (existing.isPresent()) {
            return existingResponse(existing.get(), kind, counterScope, scope);
        }
        long sequence = store.nextSequence(kind, counterScope);
        String value = IdFormatter.format(
                kind, scope, sequence, year
        );

        IssuedId issuedId = new IssuedId(
                value,
                kind,
                counterScope,
                sequence,
                request.requestKey(),
                request.issuedBy()
        );
        boolean saved = store.saveIssued(issuedId);
        if (saved) {
            logAfterCommit(issuedId);
            return new IssueIdResponse(
                    kind,
                    value,
                    true
            );
        }
        IssuedId previous = store
                .findByRequestKey(request.requestKey())
                .orElseThrow(() -> new IllegalStateException(
                        "Existing issued ID not found"
                ));

        return existingResponse(previous, kind, counterScope, scope);

    }

    private static void logAfterCommit(IssuedId id) {
        String contextId = MDC.get("correlationId");
        String correlationId = contextId == null || contextId.isBlank()
                ? UUID.randomUUID().toString() : contextId;

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            logIssued(id, correlationId);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                logIssued(id, correlationId);
            }
        });
    }

    private static void logIssued(IssuedId id, String correlationId) {
        LOG.info("Issued kind={} scope={} number={} correlationId={}",
                id.kind(), id.scope(), id.value(), correlationId);

        long capacity = id.kind().maxSequence();
        if (id.sequence() > capacity * 9 / 10) {
            LOG.warn("Counter above 90% kind={} scope={} sequence={} capacity={} correlationId={}",
                    id.kind(), id.scope(), id.sequence(), capacity, correlationId);
        }
    }

    private IssueIdResponse existingResponse(
            IssuedId previous,
            IdKind kind,
            String counterScope,
            IdScope scope) {

        // The server selects the counter year. A retry can arrive in a later year.
        boolean sameScope = switch (kind) {
            case PERMIT -> previous.scope().startsWith(scope.region() + "-");
            case EXPORT_CERT -> previous.scope().startsWith(scope.country() + "-");
            case TRANSFER, CONSIGNMENT -> true;
            default -> previous.scope().equals(counterScope);
        };

        if (previous.kind() != kind ||
                !sameScope ||
                (kind == IdKind.IMPORT_AUTHORITY &&
                        !previous.value().endsWith("-" + scope.country()))) {

            throw new IdException(
                    "KEY_REUSED",
                    "Request key already used with different data"
            );
        }

        return new IssueIdResponse(
                previous.kind(),
                previous.value(),
                false
        );
    }
}
