package dev.jobhunt.offers.domain

import spock.lang.PendingFeature
import spock.lang.Specification

class SkillSpec extends Specification {

    @PendingFeature(reason = "TODO(architect): offers domain")
    def "'#input' is normalized to the same skill as 'Spring Boot'"() {
        expect:
        new Skill(input) == new Skill('Spring Boot')
        new Skill(input).name() == 'spring-boot'

        where:
        input << ['Spring Boot', 'spring-boot', ' SPRING BOOT ', 'spring_boot']
    }

    @PendingFeature(reason = "TODO(architect): offers domain")
    def "different skills are not equal"() {
        expect:
        new Skill('Java') != new Skill('Kotlin')
    }

    @PendingFeature(reason = "TODO(architect): offers domain")
    def "rejects blank skill '#input'"() {
        when:
        new Skill(input)

        then:
        thrown(IllegalArgumentException)

        where:
        input << [null, '', '   ']
    }
}
