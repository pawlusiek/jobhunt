package dev.jobhunt.profile.adapter.in.web

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import org.testcontainers.postgresql.PostgreSQLContainer
import spock.lang.PendingFeature
import spock.lang.Specification

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.function.Predicate

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT

/**
 * End-to-end through HTTP, real PostgreSQL (Testcontainers), real Flyway migrations.
 * Requires Docker running locally; GitHub Actions runners have it.
 */
@SpringBootTest(webEnvironment = RANDOM_PORT)
class CandidateApiIT extends Specification {

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer('postgres:17-alpine').tap { it.start() }

    @Value('${local.server.port}')
    int port

    RestClient http

    def setup() {
        http = RestClient.builder()
                .requestFactory(new JdkClientHttpRequestFactory()) // supports PATCH
                .baseUrl("http://localhost:$port/api/v1/candidates")
                // assert on status codes instead of throwing on 4xx/5xx
                .defaultStatusHandler({ true } as Predicate<HttpStatusCode>,
                        { request, response -> } as RestClient.ResponseSpec.ErrorHandler)
                .build()
    }

    def "registers and reads a candidate"() {
        when:
        def created = post([email: 'Anna@Example.com', fullName: 'Anna Nowak', headline: 'Tech Lead'])

        then:
        created.statusCode.value() == 201
        created.headers.location != null
        created.body.email == 'anna@example.com'

        when:
        def fetched = http.get().uri('/{id}', created.body.id).retrieve().toEntity(Map)

        then:
        fetched.statusCode.value() == 200
        fetched.body.fullName == 'Anna Nowak'
    }

    def "rejects duplicate email with 409"() {
        given:
        def body = [email: 'dup@example.com', fullName: 'Dup']
        post(body)

        when:
        def r = post(body)

        then:
        r.statusCode.value() == 409
        r.headers.contentType.isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
        r.body.type == 'urn:problem-type:candidate-already-exists'
        r.body.status == 409
        r.body.detail == 'Candidate with this email already exists'
    }

    def "returns 404 for unknown candidate"() {
        expect:
        http.get().uri('/{id}', '00000000-0000-0000-0000-000000000000')
                .retrieve().toBodilessEntity().statusCode.value() == 404
    }

    def "rejects invalid request with 400: #reason"() {
        expect:
        post(body).statusCode.value() == 400

        where:
        reason          | body
        'invalid email' | [email: 'not-an-email', fullName: 'Jan']
        'blank name'    | [email: 'jan2@example.com', fullName: '']
        'missing name'  | [email: 'jan3@example.com']
    }

    def "updates only the provided fields"() {
        given:
        def id = post([email: 'upd1@example.com', fullName: 'Anna Nowak', headline: 'Tech Lead']).body.id

        when:
        def updated = patch(id, [fullName: 'Anna Kowalska'])

        then:
        updated.statusCode.value() == 200
        updated.body.fullName == 'Anna Kowalska'
        updated.body.headline == 'Tech Lead'
        get(id).body.fullName == 'Anna Kowalska'
    }

    def "headline #headline clears it"() {
        given:
        def id = post([email: "upd-${UUID.randomUUID()}@example.com".toString(), fullName: 'Anna', headline: 'Tech Lead']).body.id

        when:
        def updated = patch(id, [headline: headline])

        then:
        updated.statusCode.value() == 200
        updated.body.headline == null
        updated.body.fullName == 'Anna'

        where:
        headline << [null, '  ']
    }

    def "ignores an attempt to change the email"() {
        given:
        def id = post([email: 'upd2@example.com', fullName: 'Anna']).body.id

        when:
        def updated = patch(id, [email: 'other@example.com', headline: 'New'])

        then:
        updated.statusCode.value() == 200
        updated.body.email == 'upd2@example.com'
        updated.body.headline == 'New'
    }

    def "update returns 404 for unknown candidate"() {
        expect:
        patch('00000000-0000-0000-0000-000000000000', [fullName: 'X']).statusCode.value() == 404
    }

    def "update rejects invalid values with 400: #reason"() {
        given:
        def id = post([email: "upd-${UUID.randomUUID()}@example.com".toString(), fullName: 'Anna']).body.id

        expect:
        patch(id, body).statusCode.value() == 400

        where:
        reason               | body
        'blank name'         | [fullName: '']
        'null name'          | [fullName: null]
        'name not a string'  | [fullName: 42]
        'headline too long'  | [headline: 'x' * 221]
    }

    @PendingFeature(reason = "TODO(architect): optimistic locking")
    def "GET returns the current version as ETag"() {
        given:
        def id = post([email: 'etag1@example.com', fullName: 'Anna']).body.id

        expect:
        get(id).headers.getETag() != null
    }

    @PendingFeature(reason = "TODO(architect): optimistic locking")
    def "PATCH with the current If-Match succeeds and returns a new ETag"() {
        given:
        def id = post([email: 'etag2@example.com', fullName: 'Anna']).body.id
        def etag = get(id).headers.getETag()

        when:
        def updated = patch(id, [headline: 'New'], etag)

        then:
        updated.statusCode.value() == 200
        updated.headers.getETag() != null
        updated.headers.getETag() != etag
    }

    @PendingFeature(reason = "TODO(architect): optimistic locking")
    def "PATCH with a stale If-Match returns 409"() {
        given:
        def id = post([email: 'etag3@example.com', fullName: 'Anna']).body.id
        def staleEtag = get(id).headers.getETag()
        patch(id, [headline: 'First'], staleEtag)

        when:
        def conflicting = patch(id, [headline: 'Second'], staleEtag)

        then:
        conflicting.statusCode.value() == 409
        get(id).body.headline == 'First'
    }

    @PendingFeature(reason = "TODO(architect): optimistic locking")
    def "two concurrent updates with the same version - exactly one succeeds"() {
        given:
        def id = post([email: 'etag4@example.com', fullName: 'Anna']).body.id
        def etag = get(id).headers.getETag()
        def start = new CountDownLatch(1)
        def pool = Executors.newFixedThreadPool(2)

        when:
        def futures = ['A', 'B'].collect { name ->
            pool.submit({ start.await(); patch(id, [headline: name], etag).statusCode.value() })
        }
        start.countDown()
        def statuses = futures*.get()
        pool.shutdown()

        then:
        statuses.sort() == [200, 409]
    }

    private get(String id) {
        http.get().uri('/{id}', id).retrieve().toEntity(Map)
    }

    private patch(String id, Map body, String ifMatch = null) {
        def request = http.patch().uri('/{id}', id).contentType(MediaType.APPLICATION_JSON)
        if (ifMatch != null) {
            request = request.header('If-Match', ifMatch)
        }
        request.body(body).retrieve().toEntity(Map)
    }

    private post(Map body) {
        http.post()
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(Map)
    }
}
