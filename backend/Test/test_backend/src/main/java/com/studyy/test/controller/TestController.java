package com.studyy.test.controller;

import com.studyy.test.dto.ApiResponse;
import com.studyy.test.dto.request.CreateTestRequest;
import com.studyy.test.dto.request.UpdateTestRequest;
import com.studyy.test.dto.response.StudyTestResponse;
import com.studyy.test.enums.TestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import com.studyy.test.security.AuthenticatedUser;
import com.studyy.test.service.StudyTestService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tests")
public class TestController {

    private final StudyTestService studyTestService;

    public TestController(
            StudyTestService studyTestService
    ) {
        this.studyTestService =
                studyTestService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<StudyTestResponse>> createTest(

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            CreateTestRequest request
    ) {

        StudyTestResponse response =
                studyTestService.createTest(
                        user.userId(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo bài kiểm tra thành công", response));
    }

    @GetMapping("/mine")
    public ApiResponse<Page<StudyTestResponse>> getMyTests(

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @RequestParam(required = false)
            TestStatus status,

            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {

        return ApiResponse.success(
                "Lấy danh sách bài kiểm tra thành công",
                studyTestService.getMyTests(
                        user.userId(),
                        status,
                        pageable
                )
        );
    }

    @GetMapping("/{testId}")
    public ApiResponse<StudyTestResponse> getOwnedTest(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        return ApiResponse.success(
                "Lấy thông tin bài kiểm tra thành công",
                studyTestService.getOwnedTest(
                        testId,
                        user.userId()
                )
        );
    }

    @PatchMapping("/{testId}")
    public ApiResponse<StudyTestResponse> updateTest(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            UpdateTestRequest request
    ) {

        return ApiResponse.success(
                "Cập nhật bài kiểm tra thành công",
                studyTestService.updateTest(
                        testId,
                        user.userId(),
                        request
                )
        );
    }

    @DeleteMapping("/{testId}")
    public ResponseEntity<Void> deleteTest(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        studyTestService.deleteTest(
                testId,
                user.userId()
        );

        return ResponseEntity
                .noContent()
                .build();
    }

    @PostMapping("/{testId}/publish")
    public ApiResponse<StudyTestResponse> publishTest(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        return ApiResponse.success(
                "Xuất bản bài kiểm tra thành công",
                studyTestService.publishTest(
                        testId,
                        user.userId()
                )
        );
    }
}