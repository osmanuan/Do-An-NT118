package com.studyy.study.controller;

import com.studyy.study.dto.ApiResponse;
import com.studyy.study.dto.EndActiveSessionRequest;
import com.studyy.study.service.StudySessionService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Endpoint noi bo cho auth service goi sang khi user dang xuat.
 *
 * <p>Bao ve bang header {@code X-Internal-Secret} (so sanh constant-time).
 * Study service chi nghe 127.0.0.1 nen endpoint nay khong lo ra internet,
 * nhung van can secret de mot process khac tren cung may khong tu dong
 * dong phien cua user khac.
 */
@RestController
@RequestMapping("/internal/study-sessions")
public class InternalStudySessionController {

    private final StudySessionService studySessionService;
    private final String internalSecret;

    public InternalStudySessionController(
            StudySessionService studySessionService,
            @Value("${app.internal.secret}") String internalSecret
    ) {
        this.studySessionService = studySessionService;
        this.internalSecret = internalSecret;
    }

    @PostMapping("/end-active")
    public ResponseEntity<ApiResponse<Void>> endActiveSession(
            @RequestHeader(value = "X-Internal-Secret", required = false)
            String providedSecret,

            @Valid
            @RequestBody
            EndActiveSessionRequest request
    ) {

        if (!matches(providedSecret)) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(
                            false,
                            "Internal secret không hợp lệ",
                            null
                    ));
        }

        studySessionService.endActiveSessionForLogout(request.userId());

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Đã đóng phiên học đang hoạt động",
                        null
                )
        );
    }

    /**
     * So sanh constant-time de khong ro ri secret qua thoi gian phan hoi.
     */
    private boolean matches(String provided) {

        if (provided == null || internalSecret == null) {
            return false;
        }

        return MessageDigest.isEqual(
                provided.getBytes(StandardCharsets.UTF_8),
                internalSecret.getBytes(StandardCharsets.UTF_8)
        );
    }
}
