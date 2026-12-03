package com.studyy.test.controller;

import com.studyy.test.dto.ApiResponse;
import com.studyy.test.dto.request.CreateOptionRequest;
import com.studyy.test.dto.request.BulkCreateQuestionsRequest;
import com.studyy.test.dto.request.CreateQuestionRequest;
import com.studyy.test.dto.request.UpdateOptionRequest;
import com.studyy.test.dto.request.UpdateQuestionRequest;
import com.studyy.test.dto.response.OptionResponse;
import com.studyy.test.dto.response.QuestionResponse;
import com.studyy.test.security.AuthenticatedUser;
import com.studyy.test.service.TestQuestionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tests/{testId}/questions")
public class TestQuestionController {

    private final TestQuestionService questionService;

    public TestQuestionController(
            TestQuestionService questionService
    ) {
        this.questionService = questionService;
    }

    @GetMapping
    public ApiResponse<List<QuestionResponse>> getQuestions(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        return ApiResponse.success(
                "Lấy danh sách câu hỏi thành công",
                questionService.getQuestionsForOwner(
                        testId,
                        user.userId()
                )
        );
    }

    @PostMapping
    public ResponseEntity<ApiResponse<QuestionResponse>> addQuestion(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            CreateQuestionRequest request
    ) {

        QuestionResponse response =
                questionService.addQuestion(
                        testId,
                        user.userId(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Thêm câu hỏi thành công", response));
    }

    @PostMapping("/bulk")
    public ResponseEntity<ApiResponse<List<QuestionResponse>>> addQuestionsBulk(
            @PathVariable Long testId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody BulkCreateQuestionsRequest request
    ) {
        List<QuestionResponse> response = questionService.addQuestionsBulk(
                testId,
                user.userId(),
                request
        );
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo danh sách câu hỏi thành công", response));
    }

    @PatchMapping("/{questionId}")
    public ApiResponse<QuestionResponse> updateQuestion(

            @PathVariable
            Long testId,

            @PathVariable
            Long questionId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            UpdateQuestionRequest request
    ) {

        return ApiResponse.success(
                "Cập nhật câu hỏi thành công",
                questionService.updateQuestion(
                        testId,
                        questionId,
                        user.userId(),
                        request
                )
        );
    }

    @DeleteMapping("/{questionId}")
    public ResponseEntity<Void> deleteQuestion(

            @PathVariable
            Long testId,

            @PathVariable
            Long questionId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        questionService.deleteQuestion(
                testId,
                questionId,
                user.userId()
        );

        return ResponseEntity
                .noContent()
                .build();
    }

    @PostMapping("/{questionId}/options")
    public ResponseEntity<ApiResponse<OptionResponse>> addOption(

            @PathVariable
            Long testId,

            @PathVariable
            Long questionId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            CreateOptionRequest request
    ) {

        OptionResponse response =
                questionService.addOption(
                        testId,
                        questionId,
                        user.userId(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Thêm đáp án thành công", response));
    }

    @PatchMapping("/{questionId}/options/{optionId}")
    public ApiResponse<OptionResponse> updateOption(

            @PathVariable
            Long testId,

            @PathVariable
            Long questionId,

            @PathVariable
            Long optionId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            UpdateOptionRequest request
    ) {

        return ApiResponse.success(
                "Cập nhật đáp án thành công",
                questionService.updateOption(
                        testId,
                        questionId,
                        optionId,
                        user.userId(),
                        request
                )
        );
    }

    @DeleteMapping("/{questionId}/options/{optionId}")
    public ResponseEntity<Void> deleteOption(

            @PathVariable
            Long testId,

            @PathVariable
            Long questionId,

            @PathVariable
            Long optionId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        questionService.deleteOption(
                testId,
                questionId,
                optionId,
                user.userId()
        );

        return ResponseEntity
                .noContent()
                .build();
    }
}