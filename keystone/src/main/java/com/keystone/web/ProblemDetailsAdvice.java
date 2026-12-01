// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web;

import com.keystone.domain.mutation.ResourceNotFound;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;
import com.keystone.storage.OptimisticLockConflict;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.util.Set;

@RestControllerAdvice
public class ProblemDetailsAdvice {
    private static final String RULE_TYPE_PREFIX = "urn:keystone:rule:";
    private static final Set<RuleId> UNAUTHENTICATED_RULES = Set.of(
        RuleId.CAPABILITY_MISSING, RuleId.CREDENTIAL_INVALID, RuleId.SESSION_EXPIRED);

    @ExceptionHandler(ConstraintViolation.class)
    public ResponseEntity<ProblemDetail> constraintViolated(ConstraintViolation violation) {
        return problem(statusFor(violation.rule()), violation.rule(), violation.detail());
    }

    @ExceptionHandler(ResourceNotFound.class)
    public ResponseEntity<ProblemDetail> resourceMissing(ResourceNotFound missing) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, missing.getMessage());
        problem.setTitle("Resource not found");
        problem.setProperty("resource", missing.resource().toString());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(OptimisticLockConflict.class)
    public ResponseEntity<ProblemDetail> concurrentWrite(OptimisticLockConflict conflict) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, conflict.getMessage());
        problem.setTitle("Concurrent modification; retry the request");
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> unreadableBody(HttpMessageNotReadableException unreadable) {
        return problem(HttpStatus.BAD_REQUEST, RuleId.ENCODING_FORMAT, "request body is not valid JSON for this endpoint");
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ProblemDetail> badParameter(Exception badParameter) {
        return problem(HttpStatus.BAD_REQUEST, RuleId.REQUIRED_FIELD, badParameter.getMessage());
    }

    static HttpStatus statusFor(RuleId rule) {
        return switch (rule.level()) {
            case FIELD, AGGREGATE -> HttpStatus.UNPROCESSABLE_CONTENT;
            case LIFECYCLE -> HttpStatus.CONFLICT;
            case AUTHORIZATION -> UNAUTHENTICATED_RULES.contains(rule) ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN;
        };
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, RuleId rule, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(RULE_TYPE_PREFIX + rule.name()));
        problem.setTitle(rule.description());
        problem.setProperty("ruleId", rule.name());
        problem.setProperty("level", rule.level().name());
        return ResponseEntity.status(status).body(problem);
    }
}
