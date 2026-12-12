package dev.jobhunt.profile.adapter.in.web

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.web.client.RestClient
import org.testcontainers.postgresql.PostgreSQLContainer
import spock.lang.Specification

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

    private post(Map body) {
        http.post()
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(Map)
    }
}
