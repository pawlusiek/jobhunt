package dev.jobhunt.profile.domain

import spock.lang.Specification

class EmailSpec extends Specification {

    def "normalizes '#input' to '#expected'"() {
        expect:
        new Email(input).value() == expected

        where:
        input                     || expected
        'jan@example.com'         || 'jan@example.com'
        '  Jan@Example.COM  '     || 'jan@example.com'
        'a.b-c+tag@sub.domain.pl' || 'a.b-c+tag@sub.domain.pl'
    }

    def "rejects invalid email '#input'"() {
        when:
        new Email(input)

        then:
        thrown(IllegalArgumentException)

        where:
        input << [null, '', '   ', 'no-at-sign', 'two@@example.com', 'missing@tld', 'spa ce@example.com']
    }
}
