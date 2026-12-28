package so.molfr.somlits.id.domain;

public class IdException extends RuntimeException {

    private final String code;

    public IdException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}