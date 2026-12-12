package dev.jobhunt.profile.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * Aggregate root of the profile module.
 * <p>
 * Reference implementation for agents: plain Java, no framework annotations,
 * invariants enforced in the constructor and behaviour methods.
 * The domain model is owned by the architect - agents propose changes, they do not redesign it.
 */
public final class Candidate {

    private static final int MAX_NAME_LENGTH = 200;
    private static final int MAX_HEADLINE_LENGTH = 220;

    // TODO(architect): where does the version for optimistic locking live? Two options, deliberately left open:
    //  (A) in this domain class (e.g. a `long version` set by restore(..), exposed via version()) - the domain
    //      knows about versions, the adapter maps it to/from CandidateJpaEntity.version; changes the public API.
    //  (B) only in the persistence adapter (CandidateJpaEntity already has @Version) - the domain stays unaware, but
    //      the version must then travel beside the domain object (e.g. a wrapper/result type from the out port).
    //  Record the decision in a short ADR.
    private final CandidateId id;
    private final Email email;
    private final Instant createdAt;
    private String fullName;
    private String headline;

    private Candidate(CandidateId id, Email email, String fullName, String headline, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.email = Objects.requireNonNull(email, "email");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.fullName = validName(fullName);
        this.headline = validHeadline(headline);
    }

    public static Candidate register(Email email, String fullName, String headline, Instant now) {
        return new Candidate(CandidateId.newId(), email, fullName, headline, now);
    }

    /** Rebuilds an existing candidate from storage. Does not generate a new id. */
    public static Candidate restore(CandidateId id, Email email, String fullName, String headline, Instant createdAt) {
        return new Candidate(id, email, fullName, headline, createdAt);
    }

    public void changeHeadline(String newHeadline) {
        this.headline = validHeadline(newHeadline);
    }

    public void rename(String newFullName) {
        this.fullName = validName(newFullName);
    }

    private static String validName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Full name must not be blank");
        }
        var trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Full name longer than " + MAX_NAME_LENGTH);
        }
        return trimmed;
    }

    private static String validHeadline(String headline) {
        if (headline == null || headline.isBlank()) {
            return null;
        }
        var trimmed = headline.trim();
        if (trimmed.length() > MAX_HEADLINE_LENGTH) {
            throw new IllegalArgumentException("Headline longer than " + MAX_HEADLINE_LENGTH);
        }
        return trimmed;
    }

    public CandidateId id() { return id; }
    public Email email() { return email; }
    public String fullName() { return fullName; }
    public String headline() { return headline; }
    public Instant createdAt() { return createdAt; }
}
