package dev.jobhunt.offers.domain

import spock.lang.PendingFeature
import spock.lang.Specification

import java.time.Instant

class JobOfferSpec extends Specification {

    static final Instant PUBLISHED = Instant.parse('2026-01-01T10:00:00Z')

    @PendingFeature(reason = "TODO(architect): offers domain")
    def "creates an offer with all required fields"() {
        when:
        def offer = offer('justjoin', 'abc-1')

        then:
        offer.source() == new SourceId('justjoin')
        offer.externalId() == 'abc-1'
    }

    @PendingFeature(reason = "TODO(architect): offers domain")
    def "rejects offer with missing #field"() {
        when:
        build(args)

        then:
        def e = thrown(RuntimeException)
        !(e instanceof UnsupportedOperationException)   // a real validation error, not the skeleton stub

        where:
        field        | args
        'id'         | [id: null]
        'source'     | [source: null]
        'externalId' | [externalId: ' ']
        'title'      | [title: '']
        'company'    | [company: null]
        'workMode'   | [workMode: null]
        'publishedAt'| [publishedAt: null]
        'url'        | [url: null]
    }

    @PendingFeature(reason = "TODO(architect): offers domain")
    def "same source and external id identify the same offer (dedup key)"() {
        expect:
        offer('justjoin', 'abc-1') == offer('justjoin', 'abc-1')
        offer('justjoin', 'abc-1').hashCode() == offer('justjoin', 'abc-1').hashCode()
    }

    @PendingFeature(reason = "TODO(architect): offers domain")
    def "different source or external id means a different offer"() {
        expect:
        offer('justjoin', 'abc-1') != offer('nofluffjobs', 'abc-1')
        offer('justjoin', 'abc-1') != offer('justjoin', 'abc-2')
    }

    static JobOffer offer(String source, String externalId) {
        build([source: new SourceId(source), externalId: externalId])
    }

    static JobOffer build(Map args) {
        def a = [id: new OfferId(UUID.randomUUID()), source: new SourceId('justjoin'), externalId: 'abc-1',
                 title: 'Java Developer', company: 'Acme', location: 'Warsaw', workMode: WorkMode.REMOTE,
                 salary: null, skills: [new Skill('Java')] as Set, publishedAt: PUBLISHED,
                 url: URI.create('https://example.com/offers/1')] + args
        new JobOffer(a.id, a.source, a.externalId, a.title, a.company, a.location, a.workMode, a.salary,
                a.skills, a.publishedAt, a.url)
    }
}
