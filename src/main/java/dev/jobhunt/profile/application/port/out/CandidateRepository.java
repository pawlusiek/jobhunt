package dev.jobhunt.profile.application.port.out;

import dev.jobhunt.profile.domain.Candidate;
import dev.jobhunt.profile.domain.CandidateId;
import dev.jobhunt.profile.domain.Email;

import java.util.Optional;

/** Outgoing port. Implemented by an adapter in adapter.out.persistence. */
public interface CandidateRepository {

    Candidate save(Candidate candidate);

    Optional<Candidate> findById(CandidateId id);

    boolean existsByEmail(Email email);
}
