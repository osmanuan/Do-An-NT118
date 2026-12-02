package com.studyy.test.controller;

import com.studyy.test.dto.ApiResponse;
import com.studyy.test.dto.request.SaveAnswerRequest;
import com.studyy.test.dto.response.AttemptAnswerResponse;
import com.studyy.test.dto.response.AttemptResultResponse;
import com.studyy.test.dto.response.AttemptStartResponse;
import com.studyy.test.security.AuthenticatedUser;
import com.studyy.test.service.TestAttemptService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class TestAttemptController {

    private final TestAttemptService attemptService;

    public TestAttemptController(
            TestAttemptService attemptService
    ) {
        this.attemptService = attemptService;
    }

    @PostMapping("/tests/{testId}/attempts")
    public ResponseEntity<ApiResponse<AttemptStartResponse>> startAttempt(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        AttemptStartResponse response =
                attemptService.startAttempt(
                        testId,
                        user.userId()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Bắt đầu bài kiểm tra thành công", response));
    }

    @PutMapping("/attempts/{attemptId}/answer")
    public ApiResponse<AttemptAnswerResponse> saveAnswer(

            @PathVariable
            Long attemptId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            SaveAnswerRequest request
    ) {

        return ApiResponse.success(
                "Lưu câu trả lời thành công",
                attemptService.saveAnswer(
                        attemptId,
                        user.userId(),
                        request
                )
        );
    }

    @PostMapping("/attempts/{attemptId}/submit")
    public ApiResponse<AttemptResultResponse> submitAttempt(

            @PathVariable
            Long attemptId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        return ApiResponse.success(
                "Nộp bài kiểm tra thành công",
                attemptService.submitAttempt(
                        attemptId,
                        user.userId()
                )
        );
    }

    @GetMapping("/attempts/{attemptId}/result")
    public ApiResponse<AttemptResultResponse> getResult(

            @PathVariable
            Long attemptId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        return ApiResponse.success(
                "Lấy kết quả bài kiểm tra thành công",
                attemptService.getResult(
                        attemptId,
                        user.userId()
                )
        );
    }
}