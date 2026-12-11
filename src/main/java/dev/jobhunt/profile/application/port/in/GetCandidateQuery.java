package dev.jobhunt.profile.application.port.in;

import dev.jobhunt.profile.domain.Candidate;
import dev.jobhunt.profile.domain.CandidateId;

public interface GetCandidateQuery {

    /** @throws dev.jobhunt.profile.domain.CandidateNotFoundException when no candidate has this id */
    Candidate get(CandidateId id);
}
