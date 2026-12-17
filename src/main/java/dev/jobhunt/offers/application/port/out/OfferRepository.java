package dev.jobhunt.offers.application.port.out;

import dev.jobhunt.offers.domain.JobOffer;
import dev.jobhunt.offers.domain.OfferId;
import dev.jobhunt.offers.domain.SourceId;

import java.util.Optional;

/** Outgoing port. Implementation (persistence adapter) comes in a later issue. */
public interface OfferRepository {

    JobOffer save(JobOffer offer);

    Optional<JobOffer> findById(OfferId id);

    Optional<JobOffer> findBySourceAndExternalId(SourceId source, String externalId);
}
