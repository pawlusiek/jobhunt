package dev.jobhunt.offers.domain;

import java.math.BigDecimal;
import java.util.Currency;

/**
 * Salary offered. {@code max} may be null (open-ended "from 20 000"); {@code min} may be null only if
 * the architect decides "up to X" is allowed.
 */
public record SalaryRange(BigDecimal min, BigDecimal max, Currency currency, SalaryPeriod period,
                          ContractType contractType) {

    public SalaryRange {
        // TODO(architect): invariants - min <= max, positive amounts, open-ended range, currency required
        throw new UnsupportedOperationException("TODO(architect)");
    }

    public boolean isComparableTo(SalaryRange other) {
        // TODO(architect): B2B vs employment (and month vs hour, currencies) are not comparable without conversion
        throw new UnsupportedOperationException("TODO(architect)");
    }
}
