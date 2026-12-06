package com.studyy.test.service;

import com.studyy.test.dto.response.PublicOptionResponse;
import com.studyy.test.dto.response.PublicQuestionResponse;
import com.studyy.test.dto.response.PublicTestDetailResponse;
import com.studyy.test.dto.response.TestSummaryResponse;
import com.studyy.test.entity.StudyTest;
import com.studyy.test.entity.TestQuestion;
import com.studyy.test.entity.TestQuestionOption;
import com.studyy.test.enums.TestStatus;
import com.studyy.test.exception.TestNotFoundException;
import com.studyy.test.repository.StudyTestRepository;
import com.studyy.test.repository.TestQuestionOptionRepository;
import com.studyy.test.repository.TestQuestionRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PublicTestService {

    private final StudyTestRepository studyTestRepository;

    private final TestQuestionRepository questionRepository;

    private final TestQuestionOptionRepository optionRepository;

    public PublicTestService(
            StudyTestRepository studyTestRepository,
            TestQuestionRepository questionRepository,
            TestQuestionOptionRepository optionRepository
    ) {
        this.studyTestRepository =
                studyTestRepository;

        this.questionRepository =
                questionRepository;

        this.optionRepository =
                optionRepository;
    }

    /*
     * =========================================================
     * SEARCH PUBLIC TEST BY TITLE
     * =========================================================
     */

    @Transactional(readOnly = true)
    public Page<TestSummaryResponse> searchByTitle(
            String keyword,
            Pageable pageable
    ) {

        String normalizedKeyword =
                keyword == null
                        ? ""
                        : keyword.trim();

        return studyTestRepository
                .findByStatusAndDeletedAtIsNullAndTitleContainingIgnoreCase(
                        TestStatus.PUBLISHED,
                        normalizedKeyword,
                        pageable
                )
                .map(this::toSummaryResponse);
    }

    /*
     * =========================================================
     * FIND PUBLIC TEST BY SHARE CODE
     * =========================================================
     */

    @Transactional(readOnly = true)
    public PublicTestDetailResponse getByCode(
            String code
    ) {

        StudyTest test =
                studyTestRepository
                        .findByCodeAndStatusAndDeletedAtIsNull(
                                code.trim().toUpperCase(),
                                TestStatus.PUBLISHED
                        )
                        .orElseThrow(
                                () ->
                                        new TestNotFoundException(
                                                code
                                        )
                        );

        return toDetailResponse(test);
    }

    /*
     * =========================================================
     * GET PUBLIC TEST BY ID
     * =========================================================
     */

    @Transactional(readOnly = true)
    public PublicTestDetailResponse getById(
            Long testId
    ) {

        StudyTest test =
                studyTestRepository
                        .findByIdAndDeletedAtIsNull(
                                testId
                        )
                        .filter(
                                current ->
                                        current.getStatus()
                                                == TestStatus.PUBLISHED
                        )
                        .orElseThrow(
                                () ->
                                        new TestNotFoundException(
                                                testId
                                        )
                        );

        return toDetailResponse(test);
    }

    private TestSummaryResponse toSummaryResponse(
            StudyTest test
    ) {

        return new TestSummaryResponse(
                test.getId(),
                test.getCode(),
                test.getTitle(),
                test.getDescription(),
                test.getDurationSeconds(),
                test.getQuestionCount(),
                test.isShuffleQuestions(),
                test.isShuffleAnswers(),
                test.isShowResults()
        );
    }

    private PublicTestDetailResponse toDetailResponse(
            StudyTest test
    ) {

        List<PublicQuestionResponse> questions =
                questionRepository
                        .findByTest_IdOrderByQuestionOrderAsc(
                                test.getId()
                        )
                        .stream()
                        .map(this::toQuestionResponse)
                        .toList();

        return new PublicTestDetailResponse(
                test.getId(),
                test.getCode(),
                test.getTitle(),
                test.getDescription(),
                test.getDurationSeconds(),
                test.getQuestionCount(),
                test.getPublishedAt(),
                test.isShuffleQuestions(),
                test.isShuffleAnswers(),
                test.isShowResults(),
                questions
        );
    }

    private PublicQuestionResponse toQuestionResponse(
            TestQuestion question
    ) {

        List<PublicOptionResponse> options =
                optionRepository
                        .findByQuestion_IdOrderByOptionOrderAsc(
                                question.getId()
                        )
                        .stream()
                        .map(this::toOptionResponse)
                        .toList();

        return new PublicQuestionResponse(
                question.getId(),
                question.getQuestionOrder(),
                question.getContent(),
                options
        );
    }


    private PublicOptionResponse toOptionResponse(
            TestQuestionOption option
    ) {

        return new PublicOptionResponse(
                option.getId(),
                option.getOptionOrder(),
                option.getContent()
        );
    }
}