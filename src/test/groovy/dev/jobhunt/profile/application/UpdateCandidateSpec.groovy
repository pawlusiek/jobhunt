package dev.jobhunt.profile.application

import dev.jobhunt.profile.application.port.in.UpdateCandidateUseCase.UpdateCandidateCommand
import dev.jobhunt.profile.application.port.out.CandidateRepository
import dev.jobhunt.profile.domain.Candidate
import dev.jobhunt.profile.domain.CandidateId
import dev.jobhunt.profile.domain.CandidateNotFoundException
import dev.jobhunt.profile.domain.CandidateVersionConflictException
import dev.jobhunt.profile.domain.Email
import spock.lang.PendingFeature
import spock.lang.Specification

import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class UpdateCandidateSpec extends Specification {

    CandidateRepository candidates = Mock()
    Clock clock = Clock.fixed(Instant.parse('2026-01-01T10:00:00Z'), ZoneOffset.UTC)
    CandidateService service = new CandidateService(candidates, clock)

    CandidateId id = CandidateId.newId()
    Candidate existing = Candidate.restore(id, new Email('anna@example.com'), 'Anna Nowak', 'Tech Lead', clock.instant())

    def "changes only the provided full name and keeps the headline"() {
        given:
        candidates.findById(id) >> Optional.of(existing)

        when:
        def result = service.update(new UpdateCandidateCommand(id, 'Anna Kowalska', false, null, null))

        then:
        1 * candidates.save(_) >> { Candidate c -> c }
        result.fullName() == 'Anna Kowalska'
        result.headline() == 'Tech Lead'
        result.email().value() == 'anna@example.com'
    }

    def "headline #headline clears it and keeps the full name"() {
        given:
        candidates.findById(id) >> Optional.of(existing)

        when:
        def result = service.update(new UpdateCandidateCommand(id, null, true, headline, null))

        then:
        1 * candidates.save(_) >> { Candidate c -> c }
        result.headline() == null
        result.fullName() == 'Anna Nowak'

        where:
        headline << [null, '', '   ']
    }

    def "throws not found for unknown candidate"() {
        given:
        candidates.findById(id) >> Optional.empty()

        when:
        service.update(new UpdateCandidateCommand(id, 'X', false, null, null))

        then:
        thrown(CandidateNotFoundException)
        0 * candidates.save(*_)
    }

    def "rejects a blank full name"() {
        given:
        candidates.findById(id) >> Optional.of(existing)

        when:
        service.update(new UpdateCandidateCommand(id, ' ', false, null, null))

        then:
        thrown(IllegalArgumentException)
        0 * candidates.save(*_)
    }

    @PendingFeature(reason = "TODO(architect): optimistic locking")
    def "stale expected version results in a conflict"() {
        given:
        candidates.findById(id) >> Optional.of(existing)
        candidates.save(_, 1L) >> { throw new CandidateVersionConflictException(id) }

        when:
        service.update(new UpdateCandidateCommand(id, 'Anna Kowalska', false, null, 1L))

        then:
        thrown(CandidateVersionConflictException)
    }
}
