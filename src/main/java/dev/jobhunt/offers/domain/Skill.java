package dev.jobhunt.offers.domain;

/** A required skill. Equality is by normalized name: "Spring Boot" == "spring-boot". */
public record Skill(String name) {

    public Skill {
        // TODO(architect): normalization (trim, lower-case, separators) and validation; name() returns the normalized form
        throw new UnsupportedOperationException("TODO(architect)");
    }
}
