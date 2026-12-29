package so.molfr.somlits.id.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import so.molfr.somlits.id.domain.IdException;

@RestControllerAdvice(assignableTypes = IdController.class)
public class IdExceptionHandler {

    @ExceptionHandler(IdException.class)
    public ProblemDetail handleIdError(IdException error) {
        HttpStatus status = switch (error.getCode()) {
            case "KEY_REUSED", "SEQUENCE_FULL" -> HttpStatus.UNPROCESSABLE_ENTITY;
            default -> HttpStatus.BAD_REQUEST;
        };
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, error.getMessage());
        problem.setProperty("code", error.getCode());
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleInvalidBody() {
        return handleIdError(new IdException("BAD_SCOPE", "A valid JSON request body is required"));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail handleMissingValue() {
        return handleIdError(new IdException("BAD_SCOPE", "ID value is required"));
    }
}
