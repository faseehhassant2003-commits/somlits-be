package so.molfr.somlits.id.application;

import so.molfr.somlits.id.domain.IdKind;
public record IssueIdResponse(
        IdKind kind,
        String value,
        boolean created
) {
}