package dev.jobhunt.profile.domain

import spock.lang.Specification

import java.time.Instant

class CandidateSpec extends Specification {

    static final Instant NOW = Instant.parse('2026-12-14T09:00:00Z')
    static final Email EMAIL = new Email('jan@example.com')

    def "registers candidate with trimmed name and a new id"() {
        when:
        def candidate = Candidate.register(EMAIL, '  Jan Kowalski ', 'Senior Java Developer', NOW)

        then:
        candidate.id() != null
        candidate.fullName() == 'Jan Kowalski'
        candidate.headline() == 'Senior Java Developer'
        candidate.createdAt() == NOW
    }

    def "headline '#headline' is stored as #expected"() {
        expect:
        Candidate.register(EMAIL, 'Jan', headline, NOW).headline() == expected

        where:
        headline      || expected
        null          || null
        '   '         || null
        ' Tech Lead ' || 'Tech Lead'
    }

    def "rejects invalid name or headline: #reason"() {
        when:
        Candidate.register(EMAIL, name, headline, NOW)

        then:
        thrown(IllegalArgumentException)

        where:
        reason                | name          | headline
        'blank name'          | ' '           | null
        'null name'           | null          | null
        'name too long'       | 'x' * 201     | null
        'headline too long'   | 'Jan'         | 'x' * 221
    }

    def "restore keeps identity"() {
        given:
        def id = CandidateId.newId()

        expect:
        Candidate.restore(id, EMAIL, 'Jan', null, NOW).id() == id
    }
}
