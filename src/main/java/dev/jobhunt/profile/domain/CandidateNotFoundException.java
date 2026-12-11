package dev.jobhunt.profile.domain;

public class CandidateNotFoundException extends RuntimeException {

    public CandidateNotFoundException(CandidateId id) {
        super("Candidate " + id + " not found");
    }
}
