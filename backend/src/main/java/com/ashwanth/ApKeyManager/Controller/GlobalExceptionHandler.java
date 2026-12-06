package com.ashwanth.ApKeyManager.Controller;

import com.ashwanth.ApKeyManager.DTO.ErrorResponse;
import com.ashwanth.ApKeyManager.Exception.LimitReachedException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(LimitReachedException.class)
    public ResponseEntity<ErrorResponse> handleLimitReachedException(LimitReachedException ex) {
        return new ResponseEntity<>(
            new ErrorResponse("limit_reached", ex.getMessage()),
            HttpStatus.FORBIDDEN
        );
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ErrorResponse> handleRuntimeException(
            RuntimeException ex,
            HttpServletRequest request
    ) {
        logger.error("Unhandled error processing {} {}", request.getMethod(), request.getRequestURI(), ex);
        return new ResponseEntity<>(
            new ErrorResponse("internal_error", "Something went wrong. Please try again."),
            HttpStatus.INTERNAL_SERVER_ERROR
        );
    }
}