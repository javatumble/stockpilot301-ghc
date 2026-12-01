package com.stockpilot.web;

import com.stockpilot.service.ProductFieldException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return ResponseEntity.badRequest().body(new ApiError(errors));
    }

    @ExceptionHandler(ProductFieldException.class)
    public ResponseEntity<ApiError> handleProductFieldError(ProductFieldException exception) {
        return ResponseEntity.status(exception.getStatus())
                .body(new ApiError(Map.of(exception.getField(), exception.getMessage())));
    }

    public record ApiError(Map<String, String> errors) {
    }
}