package com.studyy.study.controller;

import com.studyy.study.dto.ApiResponse;
import com.studyy.study.dto.StudyGoalRequest;
import com.studyy.study.dto.StudyGoalResponse;
import com.studyy.study.dto.StudyGoalWeekDay;
import com.studyy.study.dto.UpdateStudyGoalRequest;
import com.studyy.study.service.StudyGoalService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@RestController
@RequestMapping("/api/v1/study-goals")
public class StudyGoalController {

    /** Múi giờ dùng khi client không gửi {@code tz}. */
    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final StudyGoalService goalService;

    public StudyGoalController(StudyGoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<StudyGoalResponse>>> getByDate(
            Authentication authentication,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) String tz
    ) {

        ZoneId zone = parseZone(tz);
        LocalDate day = date == null ? LocalDate.now(zone) : date;

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Lấy mục tiêu học tập thành công",
                goalService.getForDate(userId(authentication), day, zone)
        ));
    }

    @GetMapping("/week")
    public ResponseEntity<ApiResponse<List<StudyGoalWeekDay>>> getWeek(
            Authentication authentication,
            @RequestParam LocalDate start,
            @RequestParam(required = false) String tz
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Lấy tóm tắt tuần thành công",
                goalService.getWeek(userId(authentication), start, parseZone(tz))
        ));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<StudyGoalResponse>> create(
            Authentication authentication,
            @RequestParam(required = false) String tz,
            @Valid @RequestBody StudyGoalRequest request
    ) {

        StudyGoalResponse response =
                goalService.create(userId(authentication), request, parseZone(tz));

        return ResponseEntity.status(HttpStatus.CREATED).body(
                new ApiResponse<>(true, "Tạo mục tiêu thành công", response)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<StudyGoalResponse>> update(
            Authentication authentication,
            @PathVariable Long id,
            @RequestParam(required = false) String tz,
            @Valid @RequestBody UpdateStudyGoalRequest request
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Cập nhật mục tiêu thành công",
                goalService.update(userId(authentication), id, request, parseZone(tz))
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            Authentication authentication,
            @PathVariable Long id
    ) {

        goalService.delete(userId(authentication), id);

        return ResponseEntity.noContent().build();
    }

    private static Long userId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }

    private static ZoneId parseZone(String tz) {

        if (tz == null || tz.isBlank()) {
            return DEFAULT_ZONE;
        }

        try {
            return ZoneId.of(tz);
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("Múi giờ không hợp lệ: " + tz);
        }
    }
}
