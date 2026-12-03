package com.studyy.study.controller;

import com.studyy.study.dto.ApiResponse;
import com.studyy.study.dto.DeviceSyncRequest;
import com.studyy.study.dto.DeviceSyncResponse;
import com.studyy.study.dto.ScheduleEventRequest;
import com.studyy.study.dto.ScheduleEventResponse;
import com.studyy.study.service.ScheduleEventService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/schedule-events")
public class ScheduleEventController {

    private final ScheduleEventService service;

    public ScheduleEventController(ScheduleEventService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ScheduleEventResponse>>> list(
            Authentication authentication,
            @RequestParam String from,
            @RequestParam String to
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Lấy lịch thành công",
                service.list(userId(authentication), parseInstant(from), parseInstant(to))
        ));
    }

    /** Tạo mới hoặc sửa theo id do client sinh (idempotent). */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ScheduleEventResponse>> upsert(
            Authentication authentication,
            @PathVariable String id,
            @Valid @RequestBody ScheduleEventRequest request
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Lưu sự kiện thành công",
                service.upsert(userId(authentication), parseUuid(id), request)
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            Authentication authentication,
            @PathVariable String id
    ) {

        service.delete(userId(authentication), parseUuid(id));

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/sync")
    public ResponseEntity<ApiResponse<DeviceSyncResponse>> sync(
            Authentication authentication,
            @Valid @RequestBody DeviceSyncRequest request
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Đồng bộ lịch thành công",
                service.sync(userId(authentication), request)
        ));
    }

    private static Long userId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }

    private static UUID parseUuid(String text) {
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Id sự kiện không hợp lệ");
        }
    }

    private static Instant parseInstant(String text) {
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Thời gian phải theo dạng ISO-8601 UTC, ví dụ 2026-12-01T00:00:00Z");
        }
    }
}
