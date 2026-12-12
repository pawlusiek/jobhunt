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

/** Maps domain errors to RFC 9457 Problem Details. Scoped to this module's controllers. */
@RestControllerAdvice(assignableTypes = CandidateController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
class ProfileErrorHandler {

    @ExceptionHandler(CandidateNotFoundException.class)
    ProblemDetail notFound(CandidateNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({CandidateAlreadyExistsException.class, DataIntegrityViolationException.class})
    ProblemDetail conflict(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Candidate with this email already exists");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
