package ru.lomg.twitter.messages;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> status(ResponseStatusException e) {
        String code =
                switch (HttpStatus.valueOf(e.getStatusCode().value())) {
                    case UNAUTHORIZED -> "UNAUTHORIZED";
                    case FORBIDDEN -> "FORBIDDEN";
                    case NOT_FOUND -> "NOT_FOUND";
                    case SERVICE_UNAVAILABLE -> "DEPENDENCY_UNAVAILABLE";
                    default -> "REQUEST_ERROR";
                };
        return ResponseEntity.status(e.getStatusCode())
                .body(
                        Map.of(
                                "error",
                                Map.of(
                                        "code",
                                        code,
                                        "message",
                                        e.getReason() == null ? "Ошибка запроса" : e.getReason())));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> validation(MethodArgumentNotValidException e) {
        return ResponseEntity.unprocessableEntity()
                .body(
                        Map.of(
                                "error",
                                Map.of(
                                        "code",
                                        "VALIDATION_ERROR",
                                        "message",
                                        "Проверьте переданные данные")));
    }
}
