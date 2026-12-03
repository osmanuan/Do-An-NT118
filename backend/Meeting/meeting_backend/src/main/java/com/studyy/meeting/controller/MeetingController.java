package com.studyy.meeting.controller;

import com.studyy.meeting.dto.ApiResponse;
import com.studyy.meeting.service.LiveKitTokenService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/meetings")
public class MeetingController {

    public record TokenRequest(
            @NotBlank @Size(max = 64) String room,
            @Size(max = 100) String displayName
    ) {
    }

    private final LiveKitTokenService tokens;

    public MeetingController(LiveKitTokenService tokens) {
        this.tokens = tokens;
    }

    /** Cap token tham gia mot phong LiveKit. Phong chua ton tai thi LiveKit tu tao. */
    @PostMapping("/token")
    public ResponseEntity<ApiResponse<LiveKitTokenService.Grant>> token(
            Authentication authentication,
            @Valid @RequestBody TokenRequest request
    ) {
        Long userId = Long.valueOf(authentication.getName());
        var grant = tokens.grant(userId, request.room(), request.displayName());
        return ResponseEntity.ok(new ApiResponse<>(true, "OK", grant));
    }
}
