package com.studyy.study.exception;

import com.studyy.study.dto.ApiResponse;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Su kien lich thuoc user khac -> 404. */
    @ExceptionHandler(ScheduleEventNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleScheduleNotFound(
            ScheduleEventNotFoundException ex
    ) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse<>(false, ex.getMessage(), null));
    }

    /** Khong tim thay muc tieu hoc tap (hoac khong thuoc user) -> 404. */
    @ExceptionHandler(StudyGoalNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleGoalNotFound(
            StudyGoalNotFoundException ex
    ) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse<>(false, ex.getMessage(), null));
    }

    /** Khong tim thay phien hoc (hoac khong thuoc user) → 404. */
    @ExceptionHandler(StudySessionNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(
            StudySessionNotFoundException ex
    ) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse<>(false, ex.getMessage(), null));
    }

    /**
     * Du lieu dau vao sai → 400.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(
            IllegalArgumentException ex
    ) {

        return ResponseEntity
                .badRequest()
                .body(new ApiResponse<>(false, ex.getMessage(), null));
    }

    /**
     * Trang thai khong cho phep thao tac (vi du pick-up khi chua hoc) → 409.
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalState(
            IllegalStateException ex
    ) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ApiResponse<>(false, ex.getMessage(), null));
    }

    /**
     * Hai request cung sua mot phien (double-tap hoac retry): @Version chan
     * request den sau. Tra 409 de client biet ma doc lai trang thai, thay vi
     * 500.
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiResponse<Void>> handleOptimisticLock(
            OptimisticLockingFailureException ex
    ) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ApiResponse<>(
                        false,
                        "Dữ liệu vừa được cập nhật bởi thao tác khác, vui lòng thử lại",
                        null
                ));
    }

    /**
     * Vi pham rang buoc DB (vi du unique index mot phien hoat dong / user).
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(
            DataIntegrityViolationException ex
    ) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ApiResponse<>(
                        false,
                        "Dữ liệu xung đột với bản ghi hiện có, vui lòng thử lại",
                        null
                ));
    }

    /** Body khong phai JSON hop le hoac sai kieu truong -> 400 theo envelope chung. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadable(
            HttpMessageNotReadableException ex
    ) {

        return ResponseEntity
                .badRequest()
                .body(new ApiResponse<>(false, "Nội dung gửi lên không hợp lệ", null));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParam(
            MissingServletRequestParameterException ex
    ) {

        return ResponseEntity
                .badRequest()
                .body(new ApiResponse<>(
                        false,
                        "Thiếu tham số bắt buộc: " + ex.getParameterName(),
                        null
                ));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex
    ) {

        return ResponseEntity
                .badRequest()
                .body(new ApiResponse<>(
                        false,
                        "Tham số không hợp lệ: " + ex.getName(),
                        null
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(
            MethodArgumentNotValidException ex
    ) {

        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("Dữ liệu không hợp lệ");

        return ResponseEntity
                .badRequest()
                .body(new ApiResponse<>(false, message, null));
    }
}
