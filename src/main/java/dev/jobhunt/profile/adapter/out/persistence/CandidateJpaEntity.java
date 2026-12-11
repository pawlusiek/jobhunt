package dev.jobhunt.profile.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

/**
 * Persistence model, separate from the domain model on purpose:
 * JPA concerns (no-arg constructor, mutable fields, @Version) stay out of the domain.
 */
@Entity
@Table(name = "candidate")
class CandidateJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 320)
    private String email;

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName;

    @Column(length = 220)
    private String headline;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    private long version;

    protected CandidateJpaEntity() {
        // for JPA
    }

    CandidateJpaEntity(UUID id, String email, String fullName, String headline, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.headline = headline;
        this.createdAt = createdAt;
    }

    void update(String fullName, String headline) {
        this.fullName = fullName;
        this.headline = headline;
    }

    UUID getId() { return id; }
    String getEmail() { return email; }
    String getFullName() { return fullName; }
    String getHeadline() { return headline; }
    Instant getCreatedAt() { return createdAt; }
}
