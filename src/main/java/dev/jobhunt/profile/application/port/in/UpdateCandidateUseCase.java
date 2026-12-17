package dev.jobhunt.profile.application.port.in;

import dev.jobhunt.profile.domain.Candidate;
import dev.jobhunt.profile.domain.CandidateId;

public interface UpdateCandidateUseCase {

    /**
     * Partial update: only the provided fields change. The email cannot be changed.
     *
     * @throws dev.jobhunt.profile.domain.CandidateNotFoundException when no candidate has this id
     * @throws IllegalArgumentException                              when a new value violates a domain invariant
     */
    Candidate update(UpdateCandidateCommand command);

    /**
     * @param fullName        new full name; {@code null} = keep the current one
     * @param changeHeadline  {@code true} when the request contained a headline (even {@code null}/blank = clear it);
     *                        {@code false} = keep the current headline
     * @param headline        new headline, only meaningful when {@code changeHeadline} is {@code true}
     * @param expectedVersion version the client read (from {@code If-Match}); {@code null} = no precondition.
     *                        TODO(architect): placeholder for carrying the expected version from the request to the
     *                        repository. Decide the type (long / dedicated value object) and whether a missing
     *                        If-Match is allowed (last-write-wins) or rejected with 428 Precondition Required.
     */
    record UpdateCandidateCommand(CandidateId id, String fullName, boolean changeHeadline, String headline,
                                  Long expectedVersion) {
    }
}
