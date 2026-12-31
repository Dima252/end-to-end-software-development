package patmal.workshops.student.impl.app.error;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import patmal.workshops.student.impl.exception.ConflictException;
import patmal.workshops.student.impl.exception.NotFoundException;
import patmal.workshops.student.impl.exception.RuleViolationException;

/**
 * Turns every exception into an {@code application/problem+json} answer. The type of the exception
 * tells the kind of the failure, and only this class knows which HTTP status that is.
 *
 * <p>The base class handles what Spring MVC raises by itself (unknown path, wrong method, wrong
 * content type and so on). The texts never contain names of Java classes.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LogManager.getLogger(ApiExceptionHandler.class);

    // ---------------------------------------------------------------- failures of the workshop system

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Object> notFound(NotFoundException e, WebRequest request) {
        return answer(e, HttpStatus.NOT_FOUND, e.getMessage(), request);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Object> conflict(ConflictException e, WebRequest request) {
        return answer(e, HttpStatus.CONFLICT, e.getMessage(), request);
    }

    @ExceptionHandler(RuleViolationException.class)
    public ResponseEntity<Object> ruleViolation(RuleViolationException e, WebRequest request) {
        return answer(e, HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage(), request);
    }

    /** Every other invalid operation: the input itself is wrong. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> wrongInput(IllegalArgumentException e, WebRequest request) {
        return answer(e, HttpStatus.BAD_REQUEST, e.getMessage(), request);
    }

    /** A bug or a failure of the machine: the details go to the log only. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> unexpected(Exception e, WebRequest request) {
        LOG.error("Unexpected failure", e);
        return answer(e, HttpStatus.INTERNAL_SERVER_ERROR, "The server failed to handle the request", request);
    }

    // ---------------------------------------------------------------- failures found by Spring MVC

    /** An upload whose multipart body is broken. Too large an upload is 413, from the base class. */
    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<Object> brokenUpload(MultipartException e, WebRequest request) {
        return answer(e, HttpStatus.BAD_REQUEST, "The body of the request is not a valid multipart upload", request);
    }

    /** Bean Validation: one entry in {@code errors} for every wrong field, in a fixed order. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldProblem> errors = e.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldProblem(error.getField(), error.getDefaultMessage()))
                .sorted(Comparator.comparing(FieldProblem::field))
                .toList();
        ProblemDetail body = e.getBody();
        body.setDetail(errors.stream()
                .map(error -> error.field() + " " + error.message())
                .collect(Collectors.joining("; ")));
        body.setProperty("errors", errors);
        return handleExceptionInternal(e, body, headers, status, request);
    }

    /** A missing body, malformed JSON, an unknown field, or a value of the wrong type. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, describe(e.getCause()));
        return handleExceptionInternal(e, body, headers, status, request);
    }

    /** A path variable or a query parameter of the wrong type, for example {@code /api/workshops/abc}. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String name = e instanceof MethodArgumentTypeMismatchException mismatch ? mismatch.getName() : e.getPropertyName();
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status,
                "'" + e.getValue() + "' is not a valid value for '" + name + "'");
        return handleExceptionInternal(e, body, headers, status, request);
    }

    /** A path that no controller has. Spring's own text speaks of a missing static resource. */
    @Override
    protected ResponseEntity<Object> handleNoResourceFoundException(
            NoResourceFoundException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, "This server has no such path");
        return handleExceptionInternal(e, body, headers, status, request);
    }

    /** All the answers pass here, so every failed request gets one line in the log. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception e, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ResponseEntity<Object> response = super.handleExceptionInternal(e, body, headers, status, request);
        if (response != null && request instanceof ServletWebRequest web) {
            String detail = response.getBody() instanceof ProblemDetail problem ? problem.getDetail() : "";
            LOG.warn("{} {} -> {}: {}", web.getHttpMethod(), web.getRequest().getRequestURI(), status.value(), detail);
        }
        return response;
    }

    // ---------------------------------------------------------------- helpers

    private ResponseEntity<Object> answer(Exception e, HttpStatus status, String detail, WebRequest request) {
        return handleExceptionInternal(e, ProblemDetail.forStatusAndDetail(status, detail),
                new HttpHeaders(), status, request);
    }

    /** Jackson's own messages contain class names, so the text is built from the kind of the failure. */
    private static String describe(Throwable cause) {
        if (cause instanceof UnrecognizedPropertyException unknown) {
            return "Unknown field '" + pathOf(unknown) + "'";
        }
        if (cause instanceof JsonMappingException wrongValue && !wrongValue.getPath().isEmpty()) {
            return "The value of '" + pathOf(wrongValue) + "' is of the wrong type or malformed";
        }
        if (cause instanceof JsonProcessingException) {
            return "The body of the request is not the JSON document that was expected";
        }
        return "The body of the request is missing or cannot be read";
    }

    /** For example {@code studentIds[1]}. */
    private static String pathOf(JsonMappingException e) {
        StringBuilder path = new StringBuilder();
        for (JsonMappingException.Reference step : e.getPath()) {
            if (step.getFieldName() == null) {
                path.append('[').append(step.getIndex()).append(']');
            } else {
                path.append(path.isEmpty() ? "" : ".").append(step.getFieldName());
            }
        }
        return path.toString();
    }
}
