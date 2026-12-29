package so.molfr.somlits.id.domain;

import java.util.Optional;

public interface IdStore {

    long nextSequence(IdKind kind, String scope);
    Optional<IssuedId> findByRequestKey(String requestKey);
    boolean saveIssued(IssuedId issuedId);
}
