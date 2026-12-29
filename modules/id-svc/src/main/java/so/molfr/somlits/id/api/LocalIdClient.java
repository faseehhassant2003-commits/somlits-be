package so.molfr.somlits.id.api;

import org.springframework.stereotype.Component;
import so.molfr.somlits.id.application.IssueId;
import so.molfr.somlits.id.application.IssueIdRequest;
import so.molfr.somlits.id.domain.IdFormatter;
import so.molfr.somlits.id.domain.IdKind;
import so.molfr.somlits.id.domain.IdScope;

@Component
class LocalIdClient implements IdClient {

    private final IssueId service;

    LocalIdClient(IssueId service) {
        this.service = service;
    }

    @Override
    public String issue(IdKind kind, IdScope scope, String requestKey, String issuedBy) {
        if (scope == null) {
            scope = new IdScope(null, null, null);
        }
        var request = new IssueIdRequest(kind, scope.region(), scope.district(),
                scope.country(), requestKey, issuedBy);
        return service.issue(request).value();
    }

    @Override
    public boolean isValid(IdKind kind, String value) {
        return IdFormatter.isValid(kind, value);
    }
}
