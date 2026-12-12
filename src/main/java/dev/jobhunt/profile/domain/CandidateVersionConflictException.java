package dev.jobhunt.profile.domain;

/**
 * The candidate was modified by someone else since the client read it (stale version).
 * Thrown by the update use case; to be mapped to 409 Conflict.
 */
public class CandidateVersionConflictException extends RuntimeException {

    public CandidateVersionConflictException(CandidateId id) {
        super("Candidate " + id + " was modified concurrently");
    }
}
