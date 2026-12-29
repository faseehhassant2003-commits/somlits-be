package so.molfr.somlits.id.application;
import so.molfr.somlits.id.domain.IdKind;
public interface IdClient {

    IssueIdResponse issue(IssueIdRequest request);
    boolean validate(IdKind kind, String value);
}