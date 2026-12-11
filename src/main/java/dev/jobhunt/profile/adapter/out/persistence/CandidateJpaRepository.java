package dev.jobhunt.profile.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface CandidateJpaRepository extends JpaRepository<CandidateJpaEntity, UUID> {

    boolean existsByEmail(String email);
}
