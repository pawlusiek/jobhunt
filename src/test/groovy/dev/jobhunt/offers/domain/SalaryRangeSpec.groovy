package dev.jobhunt.offers.domain

import spock.lang.PendingFeature
import spock.lang.Specification

import static dev.jobhunt.offers.domain.ContractType.B2B
import static dev.jobhunt.offers.domain.ContractType.EMPLOYMENT
import static dev.jobhunt.offers.domain.SalaryPeriod.MONTH

class SalaryRangeSpec extends Specification {

    static final PLN = Currency.getInstance('PLN')

    @PendingFeature(reason = "TODO(architect): offers domain")
    def "accepts valid range #min..#max #currency"() {
        when:
        def range = new SalaryRange(min, max, currency, MONTH, B2B)

        then:
        range.min() == min
        range.max() == max

        where:
        min              | max              | currency
        20000G           | 25000G           | PLN
        20000G           | 20000G           | PLN
        20000G           | null             | PLN      // open-ended "from 20 000"
        1G               | 2G               | Currency.getInstance('EUR')
    }

    @PendingFeature(reason = "TODO(architect): offers domain")
    def "rejects invalid range #min..#max #currency (#reason)"() {
        when:
        new SalaryRange(min, max, currency, MONTH, B2B)

        then:
        thrown(IllegalArgumentException)

        where:
        min    | max    | currency | reason
        25000G | 20000G | PLN      | 'min greater than max'
        0G     | 100G   | PLN      | 'min must be positive'
        -5G    | 100G   | PLN      | 'negative min'
        100G   | 0G     | PLN      | 'max must be positive'
        100G   | -1G    | PLN      | 'negative max'
        null   | null   | PLN      | 'no amount at all'
        100G   | 200G   | null     | 'currency required'
    }

    @PendingFeature(reason = "TODO(architect): offers domain")
    def "#typeA #curA and #typeB #curB are comparable: #expected"() {
        given:
        def a = new SalaryRange(10000G, 15000G, Currency.getInstance(curA), MONTH, typeA)
        def b = new SalaryRange(12000G, 18000G, Currency.getInstance(curB), MONTH, typeB)

        expect:
        a.isComparableTo(b) == expected

        where:
        typeA      | curA  | typeB      | curB  || expected
        B2B        | 'PLN' | B2B        | 'PLN' || true
        EMPLOYMENT | 'PLN' | EMPLOYMENT | 'PLN' || true
        B2B        | 'PLN' | EMPLOYMENT | 'PLN' || false  // needs conversion
        EMPLOYMENT | 'PLN' | B2B        | 'PLN' || false  // needs conversion
        B2B        | 'PLN' | B2B        | 'EUR' || false  // different currency
    }
}
