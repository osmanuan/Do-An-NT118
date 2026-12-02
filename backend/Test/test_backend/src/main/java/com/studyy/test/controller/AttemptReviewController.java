package com.studyy.test.controller;

import com.studyy.test.dto.ApiResponse;
import com.studyy.test.dto.response.AttemptReviewResponse;
import com.studyy.test.security.AuthenticatedUser;
import com.studyy.test.service.AttemptReviewService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/attempts")
public class AttemptReviewController {

    private final AttemptReviewService reviewService;

    public AttemptReviewController(
            AttemptReviewService reviewService
    ) {
        this.reviewService = reviewService;
    }

    @GetMapping("/{attemptId}/review")
    public ApiResponse<AttemptReviewResponse> reviewAttempt(

            @PathVariable
            Long attemptId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @RequestParam(
                    name = "filter",
                    defaultValue = "all"
            )
            String filter
    ) {

        AttemptReviewResponse response = switch (
                filter.trim().toLowerCase()
        ) {

            case "correct" ->
                    reviewService.reviewCorrect(
                            attemptId,
                            user.userId()
                    );

            case "wrong" ->
                    reviewService.reviewWrong(
                            attemptId,
                            user.userId()
                    );

            case "all" ->
                    reviewService.reviewAll(
                            attemptId,
                            user.userId()
                    );

            default ->
                    throw new IllegalArgumentException(
                            "filter chỉ nhận all, correct hoặc wrong"
                    );
        };

        return ApiResponse.success(
                "Lấy nội dung xem lại bài kiểm tra thành công",
                response
        );
    }
}