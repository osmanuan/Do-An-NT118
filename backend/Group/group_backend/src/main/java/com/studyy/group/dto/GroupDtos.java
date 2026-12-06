package com.studyy.group.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Request/response cua Group API, gom mot cho cho gon. */
public final class GroupDtos {

    private GroupDtos() {
    }

    public record CreateGroupRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 500) String description,
            @Min(2) @Max(50) Integer maxMembers,
            @Size(max = 50) String password,
            @Size(max = 100) String displayName
    ) {
    }

    public record JoinRequest(
            @Size(max = 50) String password,
            @Size(max = 100) String displayName
    ) {
    }

    public record JoinByCodeRequest(
            @NotBlank @Size(max = 16) String code,
            @Size(max = 50) String password,
            @Size(max = 100) String displayName
    ) {
    }

    public record BlockRequest(@NotNull Long userId) {
    }

    public record SendMessageRequest(@NotBlank @Size(max = 2000) String content) {
    }

    /** {@code code} chi tra cho thanh vien; nguoi ngoai khong thay ma moi. */
    public record GroupView(
            long id,
            String code,
            String name,
            String description,
            int maxMembers,
            long memberCount,
            boolean hasPassword,
            boolean joined,
            String role,
            Instant createdAt
    ) {
    }

    public record MemberView(
            long userId,
            String displayName,
            String role,
            Instant joinedAt,
            boolean me
    ) {
    }

    public record BlockView(long userId, String userName, Instant blockedAt) {
    }

    public record MessageView(
            long id,
            long senderUserId,
            String senderName,
            String content,
            Instant createdAt,
            boolean mine,
            boolean deleted,
            String attachmentName,
            String attachmentType,
            Integer attachmentSize
    ) {
    }
}
