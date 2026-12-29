package so.molfr.somlits.id.domain;

public record IssuedId(
        String value,
        IdKind kind,
        String scope,
        long sequence,
        String requestKey,
        String issuedBy
) {
}