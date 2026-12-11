package dev.jobhunt.profile.adapter.out.persistence;

import dev.jobhunt.profile.application.port.out.CandidateRepository;
import dev.jobhunt.profile.domain.Candidate;
import dev.jobhunt.profile.domain.CandidateId;
import dev.jobhunt.profile.domain.Email;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class CandidatePersistenceAdapter implements CandidateRepository {

    private final CandidateJpaRepository jpa;

    CandidatePersistenceAdapter(CandidateJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Candidate save(Candidate candidate) {
        var entity = jpa.findById(candidate.id().value())
                .map(existing -> {
                    existing.update(candidate.fullName(), candidate.headline());
                    return existing;
                })
                .orElseGet(() -> new CandidateJpaEntity(
                        candidate.id().value(),
                        candidate.email().value(),
                        candidate.fullName(),
                        candidate.headline(),
                        candidate.createdAt()));
        return toDomain(jpa.save(entity));
    }

    @Override
    public Optional<Candidate> findById(CandidateId id) {
        return jpa.findById(id.value()).map(CandidatePersistenceAdapter::toDomain);
    }

    @Override
    public boolean existsByEmail(Email email) {
        return jpa.existsByEmail(email.value());
    }

    private static Candidate toDomain(CandidateJpaEntity e) {
        return Candidate.restore(
                new CandidateId(e.getId()),
                new Email(e.getEmail()),
                e.getFullName(),
                e.getHeadline(),
                e.getCreatedAt());
    }
}
