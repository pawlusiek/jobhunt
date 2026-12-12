package dev.jobhunt.offers.domain;

import java.util.UUID;

/** Technical identity of a {@link JobOffer}. */
public record OfferId(UUID value) {

    public OfferId {
        // TODO(architect): null check; decide on newId()/of(String) factories like CandidateId
        throw new UnsupportedOperationException("TODO(architect)");
    }
}
