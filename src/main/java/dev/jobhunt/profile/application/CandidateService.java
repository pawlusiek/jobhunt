package dev.jobhunt.profile.application;

import dev.jobhunt.profile.application.port.in.GetCandidateQuery;
import dev.jobhunt.profile.application.port.in.RegisterCandidateUseCase;
import dev.jobhunt.profile.application.port.in.UpdateCandidateUseCase;
import dev.jobhunt.profile.application.port.out.CandidateRepository;
import dev.jobhunt.profile.domain.Candidate;
import dev.jobhunt.profile.domain.CandidateAlreadyExistsException;
import dev.jobhunt.profile.domain.CandidateId;
import dev.jobhunt.profile.domain.CandidateNotFoundException;
import dev.jobhunt.profile.domain.Email;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/**
 * Application service: orchestrates the use case, owns the transaction boundary.
 * Allowed Spring here: @Service and @Transactional only (see ADR-001).
 */
@Service
class CandidateService implements RegisterCandidateUseCase, GetCandidateQuery, UpdateCandidateUseCase {

    private final CandidateRepository candidates;
    private final Clock clock;

    CandidateService(CandidateRepository candidates, Clock clock) {
        this.candidates = candidates;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Candidate register(RegisterCandidateCommand command) {
        var email = new Email(command.email());
        if (candidates.existsByEmail(email)) {
            throw new CandidateAlreadyExistsException(email);
        }
        // Race between the check and the insert is covered by the UNIQUE constraint on email (V1 migration).
        var candidate = Candidate.register(email, command.fullName(), command.headline(), Instant.now(clock));
        return candidates.save(candidate);
    }

    @Override
    @Transactional(readOnly = true)
    public Candidate get(CandidateId id) {
        return candidates.findById(id).orElseThrow(() -> new CandidateNotFoundException(id));
    }

    @Override
    @Transactional
    public Candidate update(UpdateCandidateCommand command) {
        var candidate = candidates.findById(command.id())
                .orElseThrow(() -> new CandidateNotFoundException(command.id()));
        if (command.fullName() != null) {
            candidate.rename(command.fullName());
        }
        if (command.changeHeadline()) {
            candidate.changeHeadline(command.headline());
        }
        // TODO(architect): pass command.expectedVersion() to the repository when it is not null, i.e.
        //  candidates.save(candidate, expectedVersion), so a stale version raises CandidateVersionConflictException.
        //  Decide what a missing version means (see UpdateCandidateCommand) and the isolation/locking strategy.
        return candidates.save(candidate);
    }
}
