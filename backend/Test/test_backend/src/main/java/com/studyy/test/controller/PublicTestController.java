package com.studyy.test.controller;

import com.studyy.test.dto.ApiResponse;
import com.studyy.test.dto.response.PublicTestDetailResponse;
import com.studyy.test.dto.response.TestSummaryResponse;
import com.studyy.test.service.PublicTestService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/public/tests")
public class PublicTestController {

    private final PublicTestService publicTestService;

    public PublicTestController(
            PublicTestService publicTestService
    ) {
        this.publicTestService =
                publicTestService;
    }

    @GetMapping
    public ApiResponse<Page<TestSummaryResponse>> searchTests(
            @RequestParam(
                    name = "q",
                    required = false,
                    defaultValue = ""
            )
            String keyword,

            Pageable pageable
    ) {

        return ApiResponse.success(
                "Tìm kiếm bài kiểm tra thành công",
                publicTestService.searchByTitle(
                        keyword,
                        pageable
                )
        );
    }

    @GetMapping("/{testId}")
    public ApiResponse<PublicTestDetailResponse> getTestById(
            @PathVariable
            Long testId
    ) {

        return ApiResponse.success(
                "Lấy chi tiết bài kiểm tra thành công",
                publicTestService.getById(testId)
        );
    }

    @GetMapping("/code/{code}")
    public ApiResponse<PublicTestDetailResponse> getTestByCode(
            @PathVariable
            String code
    ) {

        return ApiResponse.success(
                "Lấy bài kiểm tra bằng mã chia sẻ thành công",
                publicTestService.getByCode(code)
        );
    }
}