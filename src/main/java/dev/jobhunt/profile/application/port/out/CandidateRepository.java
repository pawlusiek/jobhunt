package dev.jobhunt.profile.application.port.out;

import dev.jobhunt.profile.domain.Candidate;
import dev.jobhunt.profile.domain.CandidateId;
import dev.jobhunt.profile.domain.Email;

import java.util.Optional;

/** Outgoing port. Implemented by an adapter in adapter.out.persistence. */
public interface CandidateRepository {

    Candidate save(Candidate candidate);

    /**
     * Saves the candidate only if the stored version still equals {@code expectedVersion}.
     * <p>
     * TODO(architect): signature only - not used yet and not implemented by the adapter. Decide where the version
     * lives (see TODO in {@code Candidate}) and whether this stays a second method or replaces {@link #save}.
     *
     * @throws dev.jobhunt.profile.domain.CandidateVersionConflictException when the version is stale
     */
    Candidate save(Candidate candidate, long expectedVersion);

    Optional<Candidate> findById(CandidateId id);

    boolean existsByEmail(Email email);
}
