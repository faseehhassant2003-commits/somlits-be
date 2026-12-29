package so.molfr.somlits.id.application;

import org.springframework.stereotype.Service;
import so.molfr.somlits.id.domain.*;

import org.springframework.beans.factory.annotation.Autowired;
import java.time.Clock;
import java.time.Year;

import java.util.Optional;

import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;

@Service
public class IssueId implements IdClient {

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

    @Override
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

    @Override
    public boolean validate(IdKind kind, String value) {
        return IdFormatter.isValid(kind, value);
    }
}
