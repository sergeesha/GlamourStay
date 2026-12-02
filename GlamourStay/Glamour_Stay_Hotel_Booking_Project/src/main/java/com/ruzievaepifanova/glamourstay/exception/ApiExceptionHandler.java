package com.ruzievaepifanova.glamourstay.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.ruzievaepifanova.glamourstay.model.dto.ApiError;

import java.time.LocalDateTime;

// Централизованно превращает Java-исключения в понятный JSON и HTTP-код.
@RestControllerAdvice
public class ApiExceptionHandler {

    // Ошибка поиска превращается в 404 Not Found.
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(EntityNotFoundException exception) {
        return response(HttpStatus.NOT_FOUND, "ENTITY_NOT_FOUND", exception.getMessage());
    }

    // Бизнес-конфликт или нарушение ограничения БД возвращается как 409 Conflict.
    @ExceptionHandler({BusinessRuleException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ApiError> handleConflict(RuntimeException exception) {
        String message = exception instanceof DataIntegrityViolationException
                ? "Нельзя сохранить данные: проверьте уникальность и связи"
                : exception.getMessage();
        return response(HttpStatus.CONFLICT, "BUSINESS_RULE_VIOLATION", message);
    }

    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentNotValidException.class,
            HttpMessageNotReadableException.class})
    public ResponseEntity<ApiError> handleBadRequest(Exception exception) {
        String message = exception.getMessage();
        if (exception instanceof MethodArgumentNotValidException validationException
                && validationException.getBindingResult().getFieldError() != null) {
            message = validationException.getBindingResult().getFieldError().getDefaultMessage();
        }
        if (message == null || message.isBlank()) message = "Проверьте входные данные";
        return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", message);
    }

    private ResponseEntity<ApiError> response(HttpStatus status, String code, String message) {
        ApiError body = new ApiError(code, message, LocalDateTime.now());
        return ResponseEntity.status(status).body(body);
    }
}
