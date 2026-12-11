package dev.jobhunt.profile.application.port.in;

import dev.jobhunt.profile.domain.Candidate;

public interface RegisterCandidateUseCase {

    Candidate register(RegisterCandidateCommand command);

    record RegisterCandidateCommand(String email, String fullName, String headline) {
    }
}
