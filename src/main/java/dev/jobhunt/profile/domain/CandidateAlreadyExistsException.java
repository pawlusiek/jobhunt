package dev.jobhunt.profile.domain;

public class CandidateAlreadyExistsException extends RuntimeException {

    public CandidateAlreadyExistsException(Email email) {
        super("Candidate with email " + email + " already exists");
    }
}
