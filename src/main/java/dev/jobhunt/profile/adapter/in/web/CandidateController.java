package dev.jobhunt.profile.adapter.in.web;

import dev.jobhunt.profile.application.port.in.GetCandidateQuery;
import dev.jobhunt.profile.application.port.in.RegisterCandidateUseCase;
import dev.jobhunt.profile.application.port.in.RegisterCandidateUseCase.RegisterCandidateCommand;
import dev.jobhunt.profile.domain.Candidate;
import dev.jobhunt.profile.domain.CandidateId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/candidates")
class CandidateController {

    private final RegisterCandidateUseCase registerCandidate;
    private final GetCandidateQuery getCandidate;

    CandidateController(RegisterCandidateUseCase registerCandidate, GetCandidateQuery getCandidate) {
        this.registerCandidate = registerCandidate;
        this.getCandidate = getCandidate;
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
        return CandidateResponse.from(getCandidate.get(new CandidateId(id)));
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
