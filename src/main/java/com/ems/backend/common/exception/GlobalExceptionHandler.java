package com.ems.backend.common.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import com.ems.backend.auth.InvalidCredentialsException;
import com.ems.backend.common.response.ApiResponse;
import com.ems.backend.document.DocumentStorageDisabledException;
import com.ems.backend.document.DocumentStorageException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return validationFailure("Please correct the highlighted fields.", errors, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleConstraintViolation(
            ConstraintViolationException exception,
            HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (ConstraintViolation<?> violation : exception.getConstraintViolations()) {
            String property = violation.getPropertyPath().toString();
            int lastDot = property.lastIndexOf('.');
            String field = lastDot >= 0 ? property.substring(lastDot + 1) : property;
            errors.putIfAbsent(field, violation.getMessage());
        }
        return validationFailure("Please correct the highlighted fields.", errors, request);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidCredentials(HttpServletRequest request) {
        return failure(HttpStatus.UNAUTHORIZED, "Invalid email or password.", request);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(
            ResourceNotFoundException exception,
            HttpServletRequest request) {
        return failure(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(
            BusinessException exception,
            HttpServletRequest request) {
        return failure(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(org.springframework.dao.OptimisticLockingFailureException.class)
    public ResponseEntity<ApiResponse<Void>> handleConcurrentUpdate(HttpServletRequest request) {
        return failure(HttpStatus.CONFLICT, "This record has changed. Please refresh and try again.", request);
    }

    @ExceptionHandler({ConflictException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ApiResponse<Void>> handleConflict(Exception exception, HttpServletRequest request) {
        String message = exception instanceof ConflictException
                ? exception.getMessage()
                : "The request conflicts with existing data.";
        if (exception instanceof DataIntegrityViolationException) {
            logger.warn(
                    "Database constraint violation handling {} {}",
                    request.getMethod(),
                    request.getRequestURI(),
                    exception);
        }
        return failure(HttpStatus.CONFLICT, message, request);
    }

    @ExceptionHandler({UnauthorizedOperationException.class, AccessDeniedException.class})
    public ResponseEntity<ApiResponse<Void>> handleForbidden(Exception exception, HttpServletRequest request) {
        String message = exception instanceof UnauthorizedOperationException
                ? exception.getMessage()
                : "You do not have permission to perform this action.";
        return failure(HttpStatus.FORBIDDEN, message, request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(HttpServletRequest request) {
        return failure(HttpStatus.UNAUTHORIZED, "Authentication required.", request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadableRequest(HttpServletRequest request) {
        return failure(HttpStatus.BAD_REQUEST, "The request body is invalid.", request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaximumUploadSize(HttpServletRequest request) {
        return failure(HttpStatus.PAYLOAD_TOO_LARGE, "Document files must not exceed 10 MB.", request);
    }

    @ExceptionHandler(DocumentStorageDisabledException.class)
    public ResponseEntity<ApiResponse<Void>> handleDocumentStorageDisabled(HttpServletRequest request) {
        return failure(HttpStatus.SERVICE_UNAVAILABLE, "Document storage is disabled in this environment.", request);
    }

    @ExceptionHandler(DocumentStorageException.class)
    public ResponseEntity<ApiResponse<Void>> handleDocumentStorage(
            DocumentStorageException exception,
            HttpServletRequest request) {
        logger.error("Document storage failure handling {} {}", request.getMethod(), request.getRequestURI(), exception);
        return failure(HttpStatus.INTERNAL_SERVER_ERROR, "Document storage is currently unavailable.", request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception,
            HttpServletRequest request) {
        return validationFailure(
                "Please correct the highlighted fields.",
                Map.of(exception.getName(), "The value is invalid."),
                request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleMissingParameter(
            MissingServletRequestParameterException exception,
            HttpServletRequest request) {
        return validationFailure(
                "Please correct the highlighted fields.",
                Map.of(exception.getParameterName(), "This field is required."),
                request);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleMissingPart(
            MissingServletRequestPartException exception, HttpServletRequest request) {
        return validationFailure("Please correct the highlighted fields.",
                Map.of(exception.getRequestPartName(), "This field is required."), request);
    }

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<ApiResponse<Void>> handleUnknownRoute(HttpServletRequest request) {
        return failure(HttpStatus.NOT_FOUND, "The requested resource could not be found.", request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnsupportedMethod(
            HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .headers(exception.getHeaders())
                .body(ApiResponse.failure("This request method is not supported.", request.getRequestURI()));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .headers(exception.getHeaders())
                .body(ApiResponse.failure("This request format is not supported.", request.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(
            Exception exception,
            HttpServletRequest request) {
        logger.error("Unexpected error handling {} {}", request.getMethod(), request.getRequestURI(), exception);
        return failure(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again later.", request);
    }

    private ResponseEntity<ApiResponse<Map<String, String>>> validationFailure(
            String message,
            Map<String, String> errors,
            HttpServletRequest request) {
        return ResponseEntity.badRequest()
                .body(ApiResponse.validationFailure(message, errors, request.getRequestURI()));
    }

    private ResponseEntity<ApiResponse<Void>> failure(
            HttpStatus status,
            String message,
            HttpServletRequest request) {
        return ResponseEntity.status(status)
                .body(ApiResponse.failure(message, request.getRequestURI()));
    }
}
