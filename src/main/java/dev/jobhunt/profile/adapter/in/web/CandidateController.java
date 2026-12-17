package dev.jobhunt.profile.adapter.in.web;

import dev.jobhunt.profile.application.port.in.GetCandidateQuery;
import dev.jobhunt.profile.application.port.in.RegisterCandidateUseCase;
import dev.jobhunt.profile.application.port.in.RegisterCandidateUseCase.RegisterCandidateCommand;
import dev.jobhunt.profile.application.port.in.UpdateCandidateUseCase;
import dev.jobhunt.profile.application.port.in.UpdateCandidateUseCase.UpdateCandidateCommand;
import dev.jobhunt.profile.domain.Candidate;
import dev.jobhunt.profile.domain.CandidateId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/candidates")
class CandidateController {

    private final RegisterCandidateUseCase registerCandidate;
    private final GetCandidateQuery getCandidate;

    private final UpdateCandidateUseCase updateCandidate;

    CandidateController(RegisterCandidateUseCase registerCandidate, GetCandidateQuery getCandidate,
                        UpdateCandidateUseCase updateCandidate) {
        this.registerCandidate = registerCandidate;
        this.getCandidate = getCandidate;
        this.updateCandidate = updateCandidate;
    }

    @PostMapping
    ResponseEntity<CandidateResponse> register(@Valid @RequestBody RegisterCandidateRequest request) {
        var candidate = registerCandidate.register(
                new RegisterCandidateCommand(request.email(), request.fullName(), request.headline()));
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(candidate.id()).toUri();
        return ResponseEntity.created(location).body(CandidateResponse.from(candidate));
    }

    @GetMapping("/{id}")
    CandidateResponse get(@PathVariable UUID id) {
        // TODO(architect): return the current version as an ETag response header (ResponseEntity.ok().eTag(..)).
        //  Needs the version from the use case result - depends on where the version lives (see Candidate).
        return CandidateResponse.from(getCandidate.get(new CandidateId(id)));
    }

    /**
     * Partial update (JSON merge-patch style). The body is read as a map on purpose: a missing {@code headline}
     * (keep) must be distinguishable from {@code "headline": null} (clear). Unknown fields such as {@code email}
     * are ignored.
     */
    @PatchMapping("/{id}")
    CandidateResponse update(@PathVariable UUID id,
                             @RequestBody Map<String, Object> body,
                             @RequestHeader(value = "If-Match", required = false) String ifMatch) {
        var fullName = stringOrNull(body, "fullName");
        if (body.containsKey("fullName") && fullName == null) {
            throw new IllegalArgumentException("Full name must not be null");
        }
        var candidate = updateCandidate.update(new UpdateCandidateCommand(
                new CandidateId(id),
                fullName,
                body.containsKey("headline"),
                stringOrNull(body, "headline"),
                expectedVersion(ifMatch)));
        // TODO(architect): return the new version as an ETag response header (also on 200 from PATCH).
        return CandidateResponse.from(candidate);
    }

    private static Long expectedVersion(String ifMatch) {
        if (ifMatch == null) {
            return null;
        }
        // TODO(architect): parse the If-Match header (strong ETag, e.g. "3") into the expected version and carry it
        //  through UpdateCandidateCommand. Decide how to treat "*", weak ETags and malformed values (400 / 412).
        throw new UnsupportedOperationException("TODO(architect)");
    }

    private static String stringOrNull(Map<String, Object> body, String field) {
        var value = body.get(field);
        if (value != null && !(value instanceof String)) {
            throw new IllegalArgumentException("Field '" + field + "' must be a string");
        }
        return (String) value;
    }

    record RegisterCandidateRequest(
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Size(max = 200) String fullName,
            @Size(max = 220) String headline) {
    }

    record CandidateResponse(UUID id, String email, String fullName, String headline, Instant createdAt) {

        static CandidateResponse from(Candidate c) {
            return new CandidateResponse(c.id().value(), c.email().value(), c.fullName(), c.headline(), c.createdAt());
        }
    }
}
