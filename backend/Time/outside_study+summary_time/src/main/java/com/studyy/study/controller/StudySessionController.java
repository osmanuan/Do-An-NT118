package com.studyy.study.controller;

import com.studyy.study.dto.ApiResponse;
import com.studyy.study.dto.StartStudySessionRequest;
import com.studyy.study.dto.StudySessionResponse;
import com.studyy.study.dto.StudyStatisticsResponse;
import com.studyy.study.service.OutsideStudyService;
import com.studyy.study.service.StudySessionService;
import com.studyy.study.service.StudyStatisticsService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.DateTimeException;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/study-sessions")
public class StudySessionController {

    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final StudySessionService studySessionService;
    private final OutsideStudyService outsideStudyService;
    private final StudyStatisticsService statisticsService;

    public StudySessionController(
            StudySessionService studySessionService,
            OutsideStudyService outsideStudyService,
            StudyStatisticsService statisticsService
    ) {
        this.studySessionService = studySessionService;
        this.outsideStudyService = outsideStudyService;
        this.statisticsService = statisticsService;
    }

    @PostMapping("/start")
    public ResponseEntity<ApiResponse<StudySessionResponse>> startSession(
            Authentication authentication,
            @Valid @RequestBody StartStudySessionRequest request
    ) {

        Long userId = getCurrentUserId(authentication);

        StudySessionResponse response =
                studySessionService.startSession(
                        userId,
                        request.activityType()
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Bắt đầu phiên học thành công",
                        response
                )
        );
    }

    @PostMapping("/{sessionId}/end")
    public ResponseEntity<ApiResponse<StudySessionResponse>> endSession(
            Authentication authentication,
            @PathVariable Long sessionId
    ) {

        Long userId = getCurrentUserId(authentication);

        StudySessionResponse response =
                studySessionService.endSession(sessionId, userId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Kết thúc phiên học thành công",
                        response
                )
        );
    }

    /**
     * Client bao "toi van dang hoc".
     *
     * <p>Goi moi 30-60 giay khi app con mo. Neu app bi kill / mat mang / het
     * pin, server dung moc heartbeat cuoi cung de chot thoi gian thay vi
     * cong den luc nguoi dung mo lai app.
     *
     * <p>Idempotent: goi lai nhieu lan vo hai; phien da ket thuc thi tra lai
     * trang thai cuoi cung chu khong bao loi.
     */
    @PostMapping("/{sessionId}/heartbeat")
    public ResponseEntity<ApiResponse<StudySessionResponse>> heartbeat(
            Authentication authentication,
            @PathVariable Long sessionId
    ) {

        Long userId = getCurrentUserId(authentication);

        StudySessionResponse response =
                studySessionService.heartbeat(sessionId, userId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Đã ghi nhận heartbeat",
                        response
                )
        );
    }

    /**
     * Heartbeat cho phien dang hoat dong cua user (client khong nho id).
     *
     * <p>Tra 204 khi khong co phien — day la trang thai binh thuong, khong
     * phai loi. Truoc day endpoint nay tra 400 khi khong co phien, khien
     * client poll dinh ky nhan 400 lien tuc.
     */
    @PostMapping("/active/heartbeat")
    public ResponseEntity<ApiResponse<StudySessionResponse>> heartbeatActive(
            Authentication authentication
    ) {

        Long userId = getCurrentUserId(authentication);

        Optional<StudySessionResponse> response =
                studySessionService.heartbeatActive(userId);

        return response
                .map(body -> ResponseEntity.ok(
                        new ApiResponse<>(
                                true,
                                "Đã ghi nhận heartbeat",
                                body
                        )
                ))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /**
     * Phien dang hoat dong.
     *
     * <p>204 khi khong co phien (binh thuong), 200 + data khi co.
     */
    @GetMapping("/active")
    public ResponseEntity<ApiResponse<StudySessionResponse>> getActiveSession(
            Authentication authentication
    ) {

        Long userId = getCurrentUserId(authentication);

        Optional<StudySessionResponse> response =
                studySessionService.findActiveSession(userId);

        return response
                .map(body -> ResponseEntity.ok(
                        new ApiResponse<>(
                                true,
                                "Lấy phiên học đang hoạt động thành công",
                                body
                        )
                ))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /**
     * Thong ke thoi gian hoc that cua nguoi dung.
     *
     * @param month thang can xem, dang {@code yyyy-MM}; bo trong = thang hien tai
     * @param tz    mui gio de cat moc ngay / gio; bo trong = Asia/Ho_Chi_Minh
     */
    @GetMapping("/statistics")
    public ResponseEntity<ApiResponse<StudyStatisticsResponse>> statistics(
            Authentication authentication,
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String tz
    ) {

        ZoneId zone = parseZone(tz);

        YearMonth target;

        try {
            target = month == null || month.isBlank()
                    ? YearMonth.now(zone)
                    : YearMonth.parse(month);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Tháng không hợp lệ, dùng dạng yyyy-MM: " + month
            );
        }

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Lấy thống kê thời gian học thành công",
                        statisticsService.statistics(
                                getCurrentUserId(authentication),
                                target,
                                zone
                        )
                )
        );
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

    private Long getCurrentUserId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
