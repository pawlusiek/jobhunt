package dev.jobhunt.offers.domain;

import java.net.URI;
import java.time.Instant;
import java.util.Set;

/** Aggregate root. Dedup key = (source, externalId). */
public class JobOffer {

    public JobOffer(OfferId id, SourceId source, String externalId, String title, String company, String location,
                    WorkMode workMode, SalaryRange salary, Set<Skill> skills, Instant publishedAt, URI url) {
        // TODO(architect): invariants (required fields, nullable salary?, defensive copy of skills), equality by dedup key
        throw new UnsupportedOperationException("TODO(architect)");
    }

    public OfferId id() {
        // TODO(architect): accessor
        throw new UnsupportedOperationException("TODO(architect)");
    }

    public SourceId source() {
        // TODO(architect): accessor
        throw new UnsupportedOperationException("TODO(architect)");
    }

    public String externalId() {
        // TODO(architect): accessor
        throw new UnsupportedOperationException("TODO(architect)");
    }

    // TODO(architect): remaining accessors/behaviour (title, company, location, workMode, salary, skills, publishedAt, url)
}
