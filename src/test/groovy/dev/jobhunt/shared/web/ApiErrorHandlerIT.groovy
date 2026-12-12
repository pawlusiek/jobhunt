package dev.jobhunt.shared.web

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.client.RestClient
import org.testcontainers.postgresql.PostgreSQLContainer
import spock.lang.Specification

import java.util.function.Predicate

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT

/** Every API error is an RFC 9457 problem+json document. */
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(BoomController)
class ApiErrorHandlerIT extends Specification {

    @RestController
    static class BoomController {
        @GetMapping('/api/v1/test-boom')
        String boom() { throw new IllegalStateException('secret internal detail') }
    }

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer('postgres:17-alpine').tap { it.start() }

    @Value('${local.server.port}')
    int port

    RestClient http

    def setup() {
        http = RestClient.builder()
                .baseUrl("http://localhost:$port/api/v1")
                .defaultStatusHandler({ true } as Predicate<HttpStatusCode>,
                        { request, response -> } as RestClient.ResponseSpec.ErrorHandler)
                .build()
    }

    private void assertProblem(def response, int status, String kind) {
        assert response.statusCode.value() == status
        assert response.headers.contentType.isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
        ['type', 'title', 'status', 'detail', 'instance'].each { assert response.body.containsKey(it), it }
        assert response.body.status == status
        assert response.body.type == "urn:problem-type:$kind"
    }

    def "malformed JSON returns 400 problem without internals"() {
        when:
        def r = http.post().uri('/candidates').contentType(MediaType.APPLICATION_JSON)
                .body('{ not json').retrieve().toEntity(Map)

        then:
        assertProblem(r, 400, 'malformed-request')
        !r.body.detail.contains('Exception')
        !r.body.detail.contains('com.')
    }

    def "bean validation errors list offending fields"() {
        when:
        def r = http.post().uri('/candidates').contentType(MediaType.APPLICATION_JSON)
                .body([email: 'nope', fullName: '']).retrieve().toEntity(Map)

        then:
        assertProblem(r, 400, 'validation-failed')
        r.body.errors*.field.containsAll(['email', 'fullName'])
        r.body.errors.every { it.message }
    }

    def "non-UUID path variable returns 400"() {
        expect:
        assertProblem(http.get().uri('/candidates/not-a-uuid').retrieve().toEntity(Map), 400, 'invalid-parameter')
    }

    def "unknown endpoint returns 404 problem"() {
        expect:
        assertProblem(http.get().uri('/does-not-exist').retrieve().toEntity(Map), 404, 'not-found')
    }

    def "wrong HTTP method returns 405 problem"() {
        expect:
        assertProblem(http.delete().uri('/candidates').retrieve().toEntity(Map), 405, 'method-not-allowed')
    }

    def "unexpected exception returns generic 500 with traceId"() {
        when:
        def r = http.get().uri('/test-boom').retrieve().toEntity(Map)

        then:
        assertProblem(r, 500, 'internal-error')
        r.body.traceId
        !r.body.detail.contains('secret')
    }

    def "domain errors keep 404 problem from profile handler"() {
        expect:
        assertProblem(http.get().uri('/candidates/{id}', '00000000-0000-0000-0000-000000000000')
                .retrieve().toEntity(Map), 404, 'candidate-not-found')
    }
}
