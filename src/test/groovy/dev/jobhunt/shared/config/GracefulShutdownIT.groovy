package dev.jobhunt.shared.config

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.web.server.Shutdown
import org.springframework.boot.web.server.autoconfigure.ServerProperties
import org.springframework.core.env.Environment
import org.testcontainers.postgresql.PostgreSQLContainer
import spock.lang.Specification

import java.time.Duration

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT

/** Proves graceful shutdown is active, so a rollout drains in-flight requests instead of cutting them. */
@SpringBootTest(webEnvironment = RANDOM_PORT)
class GracefulShutdownIT extends Specification {

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer('postgres:17-alpine').tap { it.start() }

    @Autowired
    ServerProperties serverProperties

    @Autowired
    Environment env

    def "server shutdown is graceful"() {
        expect:
        env.getProperty('server.shutdown') == 'graceful'
        serverProperties.shutdown == Shutdown.GRACEFUL
    }

    def "shutdown phase timeout is 20 seconds"() {
        expect:
        env.getProperty('spring.lifecycle.timeout-per-shutdown-phase', Duration) == Duration.ofSeconds(20)
    }
}
