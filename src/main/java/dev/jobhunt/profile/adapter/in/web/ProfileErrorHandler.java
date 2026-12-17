package dev.jobhunt.profile.adapter.in.web;

import dev.jobhunt.profile.domain.CandidateAlreadyExistsException;
import dev.jobhunt.profile.domain.CandidateNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

/** Maps domain errors to RFC 9457 Problem Details. Scoped to this module's controllers. */
@RestControllerAdvice(assignableTypes = CandidateController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
class ProfileErrorHandler {

    @ExceptionHandler(CandidateNotFoundException.class)
    ProblemDetail notFound(CandidateNotFoundException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        problem.setType(URI.create("urn:problem-type:candidate-not-found"));
        return problem;
    }

    @ExceptionHandler({CandidateAlreadyExistsException.class, DataIntegrityViolationException.class})
    ProblemDetail conflict(RuntimeException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Candidate with this email already exists");
        problem.setType(URI.create("urn:problem-type:candidate-already-exists"));
        return problem;
    }

    // TODO(architect): map CandidateVersionConflictException to 409 Conflict (ProblemDetail), and decide whether
    //  ObjectOptimisticLockingFailureException (lost race at flush time) is mapped here as well. Not done on purpose.

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        problem.setType(URI.create("urn:problem-type:invalid-parameter"));
        return problem;
    }
}
