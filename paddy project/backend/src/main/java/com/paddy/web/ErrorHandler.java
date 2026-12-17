package com.paddy.web;

import com.paddy.service.*;
import org.springframework.http.*;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.Map;

/** Returns friendly messages only — never echoes input values (bank/ID data). */
@RestControllerAdvice
public class ErrorHandler {
    @ExceptionHandler(ApiException.class)
    ResponseEntity<Map<String, Object>> api(ApiException e) {
        return ResponseEntity.status(e.status).body(Map.of("error", e.getMessage()));
    }
    @ExceptionHandler(FarmerService.ValidationException.class)
    ResponseEntity<Map<String, Object>> validation(FarmerService.ValidationException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "Please fix the highlighted fields", "fields", e.errors));
    }
    @ExceptionHandler(BookingService.SlotFullException.class)
    ResponseEntity<Map<String, Object>> full(BookingService.SlotFullException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(Map.of("error", "This slot is full", "code", "SLOT_FULL", "alternatives", e.alternatives));
    }
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<Map<String, Object>> size() {
        return ResponseEntity.badRequest().body(Map.of("error", "File must be under 5 MB"));
    }
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ResponseEntity<Map<String, Object>> race() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Slot just changed, please try again"));
    }
    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, Object>> other(Exception e) {
        return ResponseEntity.internalServerError().body(Map.of("error", "Something went wrong. Please try again."));
    }
}
