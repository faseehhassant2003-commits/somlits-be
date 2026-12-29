package so.molfr.somlits.id.api;

import so.molfr.somlits.id.domain.IdKind;
import so.molfr.somlits.id.domain.IdScope;


public interface IdClient {

    /** Reuse the same request key when retrying the same business operation. */
    String issue(IdKind kind, IdScope scope, String requestKey, String issuedBy);

    /** Checks the format and any check digit without looking up an issued record. */
    boolean isValid(IdKind kind, String value);
}
