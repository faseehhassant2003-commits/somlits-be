package so.molfr.somlits.id.application;

import so.molfr.somlits.id.domain.IdKind;
public record IssueIdRequest(
        IdKind kind,
        String region,
        String district,
        String country,
        String requestKey,
        String issuedBy
) {
}