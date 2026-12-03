package com.studyy.study.controller;

import com.studyy.study.dto.ApiResponse;
import com.studyy.study.dto.StudySessionResponse;
import com.studyy.study.service.OutsideStudyService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1/study-sessions")
public class OutsideStudyController {

    private final OutsideStudyService outsideStudyService;

    public OutsideStudyController(OutsideStudyService outsideStudyService) {
        this.outsideStudyService = outsideStudyService;
    }

    @PostMapping("/{sessionId}/face-down")
    public ResponseEntity<ApiResponse<StudySessionResponse>> faceDown(
            Authentication authentication,
            @PathVariable Long sessionId
    ) {

        Long userId = getCurrentUserId(authentication);

        StudySessionResponse response =
                outsideStudyService.faceDown(sessionId, userId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Bắt đầu ghi nhận thời gian học",
                        response
                )
        );
    }

    @PostMapping("/{sessionId}/pick-up")
    public ResponseEntity<ApiResponse<StudySessionResponse>> pickUp(
            Authentication authentication,
            @PathVariable Long sessionId
    ) {

        Long userId = getCurrentUserId(authentication);

        StudySessionResponse response =
                outsideStudyService.pickUp(sessionId, userId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Tạm dừng ghi nhận thời gian học",
                        response
                )
        );
    }

    /**
     * Phien hoc ngoai app dang hoat dong.
     *
     * <p>204 khi khong co — cung quy uoc voi {@code GET /active}.
     */
    @GetMapping("/active/outside-study")
    public ResponseEntity<ApiResponse<StudySessionResponse>> activeOutsideStudy(
            Authentication authentication
    ) {

        Long userId = getCurrentUserId(authentication);

        StudySessionResponse response =
                outsideStudyService.getActiveOutsideStudy(userId);

        if (response == null) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Lấy phiên học ngoài app đang hoạt động thành công",
                        response
                )
        );
    }

    private Long getCurrentUserId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
