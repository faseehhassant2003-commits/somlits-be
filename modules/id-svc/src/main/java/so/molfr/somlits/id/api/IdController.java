package so.molfr.somlits.id.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import so.molfr.somlits.id.application.IssueId;
import so.molfr.somlits.id.application.IssueIdRequest;
import so.molfr.somlits.id.application.IssueIdResponse;
import so.molfr.somlits.id.domain.IdException;
import so.molfr.somlits.id.domain.IdKind;

import java.security.Principal;

@RestController
@RequestMapping("/v1/ids")
public class IdController {

    private final IssueId service;
    private final IdClient client;

    public IdController(IssueId service, IdClient client) {
        this.service = service;
        this.client = client;
    }

    public record IdRequest(String kind, String region, String district, String country) {}
    public record IdResponse(IdKind kind, String value) {}
    public record ValidationResponse(boolean valid) {}

    @PostMapping
    public ResponseEntity<IdResponse> issue(
            @RequestHeader(value = "Idempotency-Key", required = false) String requestKey,
            @RequestBody IdRequest body,
            Principal principal) {

        String issuedBy = principal == null ? "core-app" : principal.getName();
        IssueIdRequest request = new IssueIdRequest(
                parseKind(body.kind()), body.region(), body.district(), body.country(),
                requestKey, issuedBy
        );

        IssueIdResponse result = service.issue(request);
        IdResponse response = new IdResponse(result.kind(), result.value());

        if (result.created()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/validate")
    public ValidationResponse validate(
            @RequestParam(value = "kind", required = false) String kind,
            @RequestParam("value") String value) {

        return new ValidationResponse(client.isValid(parseKind(kind), value));
    }

    private IdKind parseKind(String kind) {
        if (kind == null || kind.isBlank()) {
            throw new IdException("UNKNOWN_KIND", "ID kind is required");
        }
        try {
            return IdKind.valueOf(kind);
        } catch (IllegalArgumentException e) {
            throw new IdException("UNKNOWN_KIND", "Unknown ID kind");
        }
    }
}
