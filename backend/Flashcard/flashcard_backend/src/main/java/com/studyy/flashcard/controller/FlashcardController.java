package com.studyy.flashcard.controller;

import com.studyy.flashcard.dto.ApiResponse;
import com.studyy.flashcard.dto.FlashcardFolderRequest;
import com.studyy.flashcard.dto.FlashcardFolderResponse;
import com.studyy.flashcard.dto.FlashcardInput;
import com.studyy.flashcard.dto.FlashcardPage;
import com.studyy.flashcard.dto.FlashcardResponse;
import com.studyy.flashcard.dto.FlashcardResultRequest;
import com.studyy.flashcard.dto.FlashcardResultResponse;
import com.studyy.flashcard.dto.FlashcardSetRequest;
import com.studyy.flashcard.dto.FlashcardSetResponse;
import com.studyy.flashcard.dto.FlashcardSetUpdateRequest;
import com.studyy.flashcard.dto.FlashcardStatsResponse;
import com.studyy.flashcard.enums.FlashcardImageSide;
import com.studyy.flashcard.service.FlashcardFolderService;
import com.studyy.flashcard.service.FlashcardImportParser;
import com.studyy.flashcard.service.FlashcardService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/flashcards")
public class FlashcardController {

    private final FlashcardService service;
    private final FlashcardFolderService folderService;

    public FlashcardController(FlashcardService service, FlashcardFolderService folderService) {
        this.service = service;
        this.folderService = folderService;
    }

    // ------------------------------------------------------------------ bộ

    @GetMapping("/sets")
    public ResponseEntity<ApiResponse<FlashcardPage>> list(
            Authentication authentication,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String scope,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Lấy thư viện flashcard thành công",
                service.list(userId(authentication), q, scope, sort, page, size)
        ));
    }

    @PostMapping("/sets")
    public ResponseEntity<ApiResponse<FlashcardSetResponse>> create(
            Authentication authentication,
            @Valid @RequestBody FlashcardSetRequest request
    ) {

        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                true,
                "Tạo bộ flashcard thành công",
                service.createSet(userId(authentication), request)
        ));
    }

    /**
     * Nhập bộ thẻ từ tệp. Nội dung tệp gửi thẳng trong body (không multipart),
     * tên tệp trong {@code filename} để chọn cách đọc theo đuôi.
     */
    @PostMapping("/sets/import")
    public ResponseEntity<ApiResponse<FlashcardSetResponse>> importSet(
            Authentication authentication,
            HttpServletRequest request,
            @RequestParam String filename,
            @RequestParam(required = false) String name
    ) throws IOException {

        if (request.getContentLengthLong() > FlashcardImportParser.MAX_BYTES) {
            throw new IllegalArgumentException("Tệp nhập tối đa 5 MB");
        }

        byte[] body = request.getInputStream().readNBytes(FlashcardImportParser.MAX_BYTES + 1);

        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                true,
                "Nhập bộ flashcard thành công",
                service.importSet(userId(authentication), filename, name, body)
        ));
    }

    @GetMapping("/sets/{id}")
    public ResponseEntity<ApiResponse<FlashcardSetResponse>> get(
            Authentication authentication,
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Lấy bộ flashcard thành công",
                service.getSet(userId(authentication), id)
        ));
    }

    @PutMapping("/sets/{id}")
    public ResponseEntity<ApiResponse<FlashcardSetResponse>> update(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody FlashcardSetUpdateRequest request
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Cập nhật bộ flashcard thành công",
                service.updateSet(userId(authentication), id, request)
        ));
    }

    @DeleteMapping("/sets/{id}")
    public ResponseEntity<Void> delete(
            Authentication authentication,
            @PathVariable Long id
    ) {

        service.deleteSet(userId(authentication), id);

        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ thẻ

    @PostMapping("/sets/{id}/cards")
    public ResponseEntity<ApiResponse<FlashcardResponse>> addCard(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody FlashcardInput request
    ) {

        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                true,
                "Thêm thẻ thành công",
                service.addCard(userId(authentication), id, request)
        ));
    }

    @PutMapping("/cards/{id}")
    public ResponseEntity<ApiResponse<FlashcardResponse>> updateCard(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody FlashcardInput request
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Cập nhật thẻ thành công",
                service.updateCard(userId(authentication), id, request)
        ));
    }

    @DeleteMapping("/cards/{id}")
    public ResponseEntity<Void> deleteCard(
            Authentication authentication,
            @PathVariable Long id
    ) {

        service.deleteCard(userId(authentication), id);

        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ ảnh

    /**
     * Đặt ảnh cho một mặt của thẻ ({@code front} hoặc {@code back}). Nội dung
     * ảnh gửi thẳng trong body, tối đa 1 MB, định dạng JPEG, PNG hoặc WebP.
     */
    @PutMapping("/cards/{id}/images/{side}")
    public ResponseEntity<Void> putImage(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable Long id,
            @PathVariable String side
    ) throws IOException {

        FlashcardImageSide target = parseSide(side);

        if (request.getContentLengthLong() > FlashcardService.MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("Ảnh tối đa 1 MB");
        }

        byte[] body = request.getInputStream().readNBytes(FlashcardService.MAX_IMAGE_BYTES + 1);

        service.putImage(userId(authentication), id, target, body);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/cards/{id}/images/{side}")
    public ResponseEntity<byte[]> getImage(
            Authentication authentication,
            @PathVariable Long id,
            @PathVariable String side
    ) {

        FlashcardService.ImageContent image =
                service.getImage(userId(authentication), id, parseSide(side));

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .header("Cache-Control", "private, no-cache")
                .body(image.data());
    }

    @DeleteMapping("/cards/{id}/images/{side}")
    public ResponseEntity<Void> deleteImage(
            Authentication authentication,
            @PathVariable Long id,
            @PathVariable String side
    ) {

        service.deleteImage(userId(authentication), id, parseSide(side));

        return ResponseEntity.noContent().build();
    }

    private static FlashcardImageSide parseSide(String side) {
        if ("front".equalsIgnoreCase(side)) {
            return FlashcardImageSide.FRONT;
        }
        if ("back".equalsIgnoreCase(side)) {
            return FlashcardImageSide.BACK;
        }
        throw new IllegalArgumentException("Mặt thẻ phải là front hoặc back");
    }

    // ------------------------------------------------------- kết quả, thống kê

    @PostMapping("/sets/{id}/results")
    public ResponseEntity<ApiResponse<FlashcardResultResponse>> recordResult(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody FlashcardResultRequest request
    ) {

        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                true,
                "Lưu kết quả học thành công",
                service.recordResult(userId(authentication), id, request)
        ));
    }

    @GetMapping("/sets/{id}/stats")
    public ResponseEntity<ApiResponse<FlashcardStatsResponse>> stats(
            Authentication authentication,
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Lấy thống kê flashcard thành công",
                service.stats(userId(authentication), id)
        ));
    }

    // -------------------------------------------------------------- thư mục

    @GetMapping("/folders")
    public ResponseEntity<ApiResponse<List<FlashcardFolderResponse>>> listFolders(
            Authentication authentication
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Lấy thư mục thành công",
                folderService.list(userId(authentication))
        ));
    }

    @PostMapping("/folders")
    public ResponseEntity<ApiResponse<FlashcardFolderResponse>> createFolder(
            Authentication authentication,
            @Valid @RequestBody FlashcardFolderRequest request
    ) {

        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                true,
                "Tạo thư mục thành công",
                folderService.create(userId(authentication), request.name())
        ));
    }

    @PutMapping("/folders/{id}")
    public ResponseEntity<ApiResponse<FlashcardFolderResponse>> renameFolder(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody FlashcardFolderRequest request
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Đổi tên thư mục thành công",
                folderService.rename(userId(authentication), id, request.name())
        ));
    }

    @DeleteMapping("/folders/{id}")
    public ResponseEntity<Void> deleteFolder(
            Authentication authentication,
            @PathVariable Long id
    ) {

        folderService.delete(userId(authentication), id);

        return ResponseEntity.noContent().build();
    }

    private static Long userId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
