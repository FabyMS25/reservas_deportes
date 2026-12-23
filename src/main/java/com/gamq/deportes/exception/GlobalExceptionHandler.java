package com.gamq.deportes.exception;

import com.gamq.deportes.dto.response.ApiError;
import com.gamq.deportes.service.UsuariosSessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import jakarta.servlet.http.HttpServletRequest;

@ControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(UsuariosSessionService.SessionExpiredException.class)
    public final ResponseEntity<ApiError> handleUsuariosSessionExpired(
            UsuariosSessionService.SessionExpiredException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiError.of(
                "SESSION_EXPIRED", ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public final ResponseEntity<ApiError> handleAccessDenied(
            org.springframework.security.access.AccessDeniedException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiError.of(
                "FORBIDDEN", request.getRequestURI().endsWith("/ruat/creartasa")
                        ? "No tiene el permiso CREAR requerido para registrar una tasa en RUAT."
                        : "No tiene permiso para realizar esta operación", request.getRequestURI()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public final ResponseEntity<ApiError> handleInvalidRequest(
            IllegalArgumentException ex, HttpServletRequest request) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            message = "Los datos enviados no son válidos.";
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiError.of(
                "INVALID_REQUEST", message, request.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public final ResponseEntity<ApiError> handleAllException(Exception ex, HttpServletRequest request) {
        logger.error("Unhandled exception while handling {} {}", request.getMethod(), request.getRequestURI(), ex);
        ApiError error = ApiError.of(
                "INTERNAL_ERROR",
                "The request could not be completed",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    @ExceptionHandler(NotFoundException.class)
    public final ResponseEntity<ApiError> handleNotFoundException(
            NotFoundException ex,
            HttpServletRequest request
    ) {
        ApiError error = ApiError.of(
                "RESOURCE_NOT_FOUND",
                "The requested resource was not found",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public final ResponseEntity<ApiError> handleDuplicateKeyException(
            DuplicateKeyException ex,
            HttpServletRequest request
    ) {
        ApiError error = ApiError.of(
                "RESOURCE_ALREADY_EXISTS",
                "The resource already exists",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(OperationNotAllowedException.class)
    public final ResponseEntity<ApiError> handleOperationNotAllowedException(
            OperationNotAllowedException ex,
            HttpServletRequest request
    ) {
        ApiError error = ApiError.of(
                "OPERATION_NOT_ALLOWED",
                "The operation is not allowed",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    @ExceptionHandler(FileUploadException.class)
    public final ResponseEntity<ApiError> handleFileUploadException(
            FileUploadException ex,
            HttpServletRequest request
    ) {
        ApiError error = ApiError.of(
                "UNSUPPORTED_FILE",
                "The uploaded file is not supported",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(error);
    }
}
