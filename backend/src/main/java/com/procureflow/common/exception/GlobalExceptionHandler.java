//
//package com.procureflow.common.exception;
//
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ProblemDetail;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.MethodArgumentNotValidException;
//import org.springframework.web.bind.annotation.ExceptionHandler;
//import org.springframework.web.bind.annotation.RestControllerAdvice;
//
//@RestControllerAdvice
//public class GlobalExceptionHandler {
//
//    @ExceptionHandler(ResourceNotFoundException.class)
//    public ProblemDetail handleNotFound(ResourceNotFoundException exception) {
//        return createProblem(
//                HttpStatus.NOT_FOUND,
//                "Resource Not Found",
//                exception.getMessage(),
//                "RESOURCE_NOT_FOUND"
//        );
//    }
//
//    @ExceptionHandler(ConflictException.class)
//    public ProblemDetail handleConflict(ConflictException exception) {
//        return createProblem(
//                HttpStatus.CONFLICT,
//                "Conflict",
//                exception.getMessage(),
//                "CONFLICT"
//        );
//    }
//
//    @ExceptionHandler(BusinessRuleException.class)
//    public ProblemDetail handleBusinessRule(BusinessRuleException exception) {
//        return createProblem(
//                HttpStatus.UNPROCESSABLE_ENTITY,
//                "Business Rule Violation",
//                exception.getMessage(),
//                exception.getCode()
//        );
//    }
//
//    private ProblemDetail createProblem(
//            HttpStatus status,
//            String title,
//            String detail,
//            String code
//    ) {
//        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
//                status,
//                detail
//        );
//
//        problem.setTitle(title);
//        problem.setProperty("code", code);
//
//        return problem;
//    }
//
//    @ExceptionHandler(MethodArgumentNotValidException.class)
//    public ProblemDetail handleValidation(
//            MethodArgumentNotValidException exception
//    ) {
//        String detail = exception.getBindingResult()
//                .getFieldErrors()
//                .stream()
//                .map(error -> error.getField() + ": " + error.getDefaultMessage())
//                .findFirst()
//                .orElse("Request validation failed");
//
//        return createProblem(
//                HttpStatus.BAD_REQUEST,
//                "Validation Failed",
//                detail,
//                "VALIDATION_FAILED"
//        );
//    }
//
//    @ExceptionHandler(Exception.class)
//    public ProblemDetail handleUnexpected(Exception exception) {
//
//        return createProblem(
//                HttpStatus.INTERNAL_SERVER_ERROR,
//                "Internal Server Error",
//                "An unexpected error occurred. Please try again later.",
//                "INTERNAL_SERVER_ERROR"
//        );
//    }
//    @ExceptionHandler(ForbiddenException.class)
//    public ResponseEntity<ProblemDetail> handleForbidden(
//            ForbiddenException ex) {
//
//        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
//                HttpStatus.FORBIDDEN,
//                ex.getMessage()
//        );
//
//        problem.setProperty("code", "PF-SEC-403-FORBIDDEN");
//
//        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(problem);
//    }
//    @ExceptionHandler(ServiceValidationException.class)
//    public ResponseEntity<ProblemDetail> handleServiceValidation(
//            ServiceValidationException exception) {
//
//        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
//                HttpStatus.BAD_REQUEST,
//                exception.getMessage()
//        );
//
//        problem.setTitle("Validation failed");
//        problem.setProperty("code", exception.getCode());
//        problem.setProperty("field", exception.getField());
//
//        return ResponseEntity.badRequest().body(problem);
//    }
//}




package com.procureflow.common.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(
            ResourceNotFoundException exception
    ) {
        return createProblem(
                HttpStatus.NOT_FOUND,
                "Resource Not Found",
                exception.getMessage(),
                "RESOURCE_NOT_FOUND"
        );
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException exception) {
        return createProblem(
                HttpStatus.CONFLICT,
                "Conflict",
                exception.getMessage(),
                "CONFLICT"
        );
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ProblemDetail handleBusinessRule(
            BusinessRuleException exception
    ) {
        return createProblem(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Business Rule Violation",
                exception.getMessage(),
                exception.getCode()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(
            MethodArgumentNotValidException exception
    ) {
        String detail = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error ->
                        error.getField() + ": "
                                + error.getDefaultMessage()
                )
                .findFirst()
                .orElse("Request validation failed");

        return createProblem(
                HttpStatus.BAD_REQUEST,
                "Validation Failed",
                detail,
                "VALIDATION_FAILED"
        );
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ProblemDetail> handleForbidden(
            ForbiddenException exception
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN,
                exception.getMessage()
        );

        problem.setProperty("code", "PF-SEC-403-FORBIDDEN");

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(problem);
    }

    @ExceptionHandler(ServiceValidationException.class)
    public ResponseEntity<ProblemDetail> handleServiceValidation(
            ServiceValidationException exception
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                exception.getMessage()
        );

        problem.setTitle("Validation failed");
        problem.setProperty("code", exception.getCode());
        problem.setProperty("field", exception.getField());

        return ResponseEntity.badRequest().body(problem);
    }
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> handleResponseStatus(
            ResponseStatusException exception
    ) {
        HttpStatus status = HttpStatus.valueOf(
                exception.getStatusCode().value()
        );

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                status,
                exception.getReason() != null
                        ? exception.getReason()
                        : "Request could not be completed."
        );

        problem.setTitle(status.getReasonPhrase());
        problem.setProperty(
                "code",
                status == HttpStatus.TOO_MANY_REQUESTS
                        ? "TOO_MANY_REQUESTS"
                        : "HTTP_" + status.value()
        );

        return ResponseEntity.status(status).body(problem);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {

        // Log the complete exception and stack trace.
        log.error("Unexpected API error occurred", exception);

        return createProblem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error",
                "An unexpected error occurred. Please try again later.",
                "INTERNAL_SERVER_ERROR"
        );
    }

    private ProblemDetail createProblem(
            HttpStatus status,
            String title,
            String detail,
            String code
    ) {
        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(status, detail);

        problem.setTitle(title);
        problem.setProperty("code", code);

        return problem;
    }
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ProblemDetail> handleBadCredentials(
            BadCredentialsException ex
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
        );

        problem.setTitle("Unauthorized");

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(problem);
    }
}
