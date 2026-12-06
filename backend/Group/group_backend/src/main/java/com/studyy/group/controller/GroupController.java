package com.studyy.group.controller;

import com.studyy.group.dto.ApiResponse;
import com.studyy.group.dto.GroupDtos.BlockRequest;
import com.studyy.group.dto.GroupDtos.BlockView;
import com.studyy.group.dto.GroupDtos.CreateGroupRequest;
import com.studyy.group.dto.GroupDtos.GroupView;
import com.studyy.group.dto.GroupDtos.JoinByCodeRequest;
import com.studyy.group.dto.GroupDtos.JoinRequest;
import com.studyy.group.dto.GroupDtos.MemberView;
import com.studyy.group.dto.GroupDtos.MessageView;
import com.studyy.group.dto.GroupDtos.SendMessageRequest;
import com.studyy.group.service.GroupService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/groups")
public class GroupController {

    private final GroupService service;

    public GroupController(GroupService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<GroupView>> create(
            Authentication auth, @Valid @RequestBody CreateGroupRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ok("Đã tạo nhóm", service.create(uid(auth), req)));
    }

    @GetMapping
    public ApiResponse<List<GroupView>> list(
            Authentication auth,
            @RequestParam(defaultValue = "false") boolean mine,
            @RequestParam(required = false) String q) {
        return ok("OK", service.list(uid(auth), mine, q));
    }

    @GetMapping("/{id}")
    public ApiResponse<GroupView> get(Authentication auth, @PathVariable long id) {
        return ok("OK", service.get(uid(auth), id));
    }

    /** Xem truoc nhom tu ma moi (chua tham gia). */
    @GetMapping("/code/{code}")
    public ApiResponse<GroupView> byCode(Authentication auth, @PathVariable String code) {
        return ok("OK", service.getByCode(uid(auth), code));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(Authentication auth, @PathVariable long id) {
        service.delete(uid(auth), id);
        return ok("Đã xóa nhóm", null);
    }

    @PostMapping("/{id}/join")
    public ApiResponse<GroupView> join(
            Authentication auth, @PathVariable long id, @Valid @RequestBody(required = false) JoinRequest req) {
        JoinRequest body = req == null ? new JoinRequest(null, null) : req;
        return ok("Đã tham gia nhóm", service.join(uid(auth), id, body.password(), body.displayName()));
    }

    @PostMapping("/join-by-code")
    public ApiResponse<GroupView> joinByCode(Authentication auth, @Valid @RequestBody JoinByCodeRequest req) {
        return ok("Đã tham gia nhóm",
                service.joinByCode(uid(auth), req.code(), req.password(), req.displayName()));
    }

    @PostMapping("/{id}/leave")
    public ApiResponse<Void> leave(Authentication auth, @PathVariable long id) {
        service.leave(uid(auth), id);
        return ok("Đã rời nhóm", null);
    }

    @GetMapping("/{id}/members")
    public ApiResponse<List<MemberView>> members(Authentication auth, @PathVariable long id) {
        return ok("OK", service.members(uid(auth), id));
    }

    @GetMapping("/{id}/blocks")
    public ApiResponse<List<BlockView>> blocks(Authentication auth, @PathVariable long id) {
        return ok("OK", service.blocks(uid(auth), id));
    }

    @PostMapping("/{id}/blocks")
    public ApiResponse<Void> block(
            Authentication auth, @PathVariable long id, @Valid @RequestBody BlockRequest req) {
        service.block(uid(auth), id, req.userId());
        return ok("Đã chặn", null);
    }

    @DeleteMapping("/{id}/blocks/{userId}")
    public ApiResponse<Void> unblock(Authentication auth, @PathVariable long id, @PathVariable long userId) {
        service.unblock(uid(auth), id, userId);
        return ok("Đã bỏ chặn", null);
    }

    /** {@code after}: id tin cuoi da co, de lay tin moi (polling). */
    @GetMapping("/{id}/messages")
    public ApiResponse<List<MessageView>> messages(
            Authentication auth, @PathVariable long id, @RequestParam(required = false) Long after) {
        return ok("OK", service.messages(uid(auth), id, after));
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<ApiResponse<MessageView>> send(
            Authentication auth, @PathVariable long id, @Valid @RequestBody SendMessageRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ok("Đã gửi", service.send(uid(auth), id, req.content())));
    }

    /**
     * Gui file: noi dung tep nam thang trong body (khong multipart), ten tep o {@code filename}
     * va kieu o Content-Type; {@code caption} la chu thich tuy chon.
     */
    @PostMapping("/{id}/messages/files")
    public ResponseEntity<ApiResponse<MessageView>> sendFile(
            Authentication auth, @PathVariable long id, HttpServletRequest request,
            @RequestParam String filename, @RequestParam(required = false) String caption)
            throws IOException {
        // Kiem tra quyen truoc khi doc body de nguoi ngoai nhom khong bat server doc 5 MB.
        service.requireCanSend(uid(auth), id);
        if (request.getContentLengthLong() > GroupService.MAX_FILE_BYTES) {
            throw new IllegalArgumentException("Tệp tối đa 5 MB");
        }
        byte[] body = request.getInputStream().readNBytes(GroupService.MAX_FILE_BYTES + 1);
        return ResponseEntity.status(HttpStatus.CREATED).body(ok("Đã gửi",
                service.sendFile(uid(auth), id, filename, request.getContentType(), caption, body)));
    }

    /** Thu hoi tin cua minh. */
    @DeleteMapping("/{id}/messages/{messageId}")
    public ApiResponse<MessageView> recall(
            Authentication auth, @PathVariable long id, @PathVariable long messageId) {
        return ok("Đã thu hồi", service.recall(uid(auth), id, messageId));
    }

    @GetMapping("/{id}/messages/{messageId}/file")
    public ResponseEntity<byte[]> file(
            Authentication auth, @PathVariable long id, @PathVariable long messageId) {
        GroupService.StoredFile f = service.file(uid(auth), id, messageId);
        MediaType type;
        try {
            type = MediaType.parseMediaType(f.contentType());
        } catch (IllegalArgumentException e) {
            type = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(type)
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Disposition", ContentDisposition.attachment()
                        .filename(f.name(), java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .body(f.data());
    }

    private static long uid(Authentication auth) {
        return Long.parseLong(auth.getName());
    }

    private static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data);
    }
}
