package dev.jobhunt.profile.domain;

import java.util.Objects;
import java.util.UUID;

public record CandidateId(UUID value) {

    public CandidateId {
        Objects.requireNonNull(value, "CandidateId value must not be null");
    }

    public static CandidateId newId() {
        return new CandidateId(UUID.randomUUID());
    }

    public static CandidateId of(String value) {
        return new CandidateId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
