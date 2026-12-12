package dev.jobhunt.offers.domain;

/** Identifies the portal an offer comes from (e.g. "justjoin.it"). Half of the dedup key. */
public record SourceId(String value) {

    public SourceId {
        // TODO(architect): decide format/normalization (case, whitespace) and validation of the source code
        throw new UnsupportedOperationException("TODO(architect)");
    }
}
