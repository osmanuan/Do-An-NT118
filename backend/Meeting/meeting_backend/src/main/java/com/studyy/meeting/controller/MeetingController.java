package com.studyy.meeting.controller;

import com.studyy.meeting.dto.ApiResponse;
import com.studyy.meeting.exception.ForbiddenRoomException;
import com.studyy.meeting.security.GroupMembershipClient;
import com.studyy.meeting.service.LiveKitTokenService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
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

    private static final java.util.regex.Pattern GROUP_ROOM =
            java.util.regex.Pattern.compile("group-([0-9]{1,18})");

    private final LiveKitTokenService tokens;
    private final GroupMembershipClient groups;

    public MeetingController(LiveKitTokenService tokens, GroupMembershipClient groups) {
        this.tokens = tokens;
        this.groups = groups;
    }

    /** Cap token vao phong LiveKit cua nhom; chi thanh vien nhom moi duoc cap. */
    @PostMapping("/token")
    public ResponseEntity<ApiResponse<LiveKitTokenService.Grant>> token(
            Authentication authentication,
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody TokenRequest request
    ) {
        Long userId = Long.valueOf(authentication.getName());
        var m = GROUP_ROOM.matcher(request.room());
        if (!m.matches()) {
            throw new IllegalArgumentException("Chỉ có phòng gọi của nhóm (group-<id>)");
        }
        if (!groups.isMember(authorization.substring(7), Long.parseLong(m.group(1)))) {
            throw new ForbiddenRoomException("Bạn không phải thành viên của nhóm này");
        }
        var grant = tokens.grant(userId, request.room(), request.displayName());
        return ResponseEntity.ok(new ApiResponse<>(true, "OK", grant));
    }
}
