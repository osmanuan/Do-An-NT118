package com.studyy.test.service;

import com.studyy.test.dto.request.CreateTestRequest;
import com.studyy.test.dto.request.UpdateTestRequest;
import com.studyy.test.dto.response.StudyTestResponse;
import com.studyy.test.entity.StudyTest;
import com.studyy.test.entity.TestQuestion;
import com.studyy.test.enums.TestStatus;
import com.studyy.test.exception.TestAccessDeniedException;
import com.studyy.test.exception.TestNotFoundException;
import com.studyy.test.exception.TestPublishValidationException;
import com.studyy.test.repository.StudyTestRepository;
import com.studyy.test.repository.TestQuestionOptionRepository;
import com.studyy.test.repository.TestQuestionRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;

@Service
public class StudyTestService {

    private static final String CODE_CHARACTERS =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private static final int CODE_LENGTH = 8;

    private static final int MAX_CODE_GENERATION_ATTEMPTS = 10;

    private final StudyTestRepository studyTestRepository;

    private final TestQuestionRepository questionRepository;

    private final TestQuestionOptionRepository optionRepository;

    private final SecureRandom secureRandom =
            new SecureRandom();

    public StudyTestService(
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

    @Transactional(readOnly = true)
    public Page<StudyTestResponse> getMyTests(
            Long ownerUserId,
            TestStatus status,
            Pageable pageable
    ) {

        Page<StudyTest> tests;

        if (status == null) {
            tests = studyTestRepository
                    .findByOwnerUserIdAndDeletedAtIsNull(
                            ownerUserId,
                            pageable
                    );
        } else {
            tests = studyTestRepository
                    .findByOwnerUserIdAndStatusAndDeletedAtIsNull(
                            ownerUserId,
                            status,
                            pageable
                    );
        }

        return tests.map(this::toResponse);
    }

    @Transactional
    public StudyTestResponse createTest(
            Long ownerUserId,
            CreateTestRequest request
    ) {

        StudyTest test = new StudyTest();

        test.setOwnerUserId(ownerUserId);

        test.setCode(
                generateUniqueCode()
        );

        test.setTitle(
                request.title().trim()
        );

        test.setDescription(
                request.description().trim()
        );

        test.setDurationSeconds(
                request.durationSeconds()
        );

        if (request.shuffleQuestions() != null) {
            test.setShuffleQuestions(
                    request.shuffleQuestions()
            );
        }

        if (request.shuffleAnswers() != null) {
            test.setShuffleAnswers(
                    request.shuffleAnswers()
            );
        }

        if (request.showResults() != null) {
            test.setShowResults(
                    request.showResults()
            );
        }

        StudyTest savedTest =
                studyTestRepository.save(test);

        return toResponse(savedTest);
    }

    @Transactional(readOnly = true)
    public StudyTestResponse getTestById(
            Long testId
    ) {

        StudyTest test =
                findActiveTest(testId);

        return toResponse(test);
    }

    @Transactional(readOnly = true)
    public StudyTestResponse getOwnedTest(
            Long testId,
            Long ownerUserId
    ) {

        StudyTest test =
                findActiveTest(testId);

        validateOwner(
                test,
                ownerUserId
        );

        return toResponse(test);
    }

    @Transactional
    public StudyTestResponse updateTest(
            Long testId,
            Long ownerUserId,
            UpdateTestRequest request
    ) {

        StudyTest test =
                findActiveTest(testId);

        validateOwner(
                test,
                ownerUserId
        );

        if (request.title() != null) {

            String title =
                    request.title().trim();

            if (title.isEmpty()) {
                throw new IllegalArgumentException(
                        "Tên bài kiểm tra không được để trống"
                );
            }

            test.setTitle(title);
        }

        if (request.description() != null) {

            String description =
                    request.description().trim();

            if (description.isEmpty()) {
                throw new IllegalArgumentException(
                        "Mô tả không được để trống"
                );
            }

            test.setDescription(description);
        }

        if (request.durationSeconds() != null) {

            test.setDurationSeconds(
                    request.durationSeconds()
            );
        }

        if (request.shuffleQuestions() != null) {
            test.setShuffleQuestions(
                    request.shuffleQuestions()
            );
        }

        if (request.shuffleAnswers() != null) {
            test.setShuffleAnswers(
                    request.shuffleAnswers()
            );
        }

        if (request.showResults() != null) {
            test.setShowResults(
                    request.showResults()
            );
        }

        StudyTest savedTest =
                studyTestRepository.save(test);

        return toResponse(savedTest);
    }

    @Transactional
    public void deleteTest(
            Long testId,
            Long ownerUserId
    ) {

        StudyTest test =
                findActiveTest(testId);

        validateOwner(
                test,
                ownerUserId
        );

        test.setDeletedAt(
                Instant.now()
        );

        studyTestRepository.save(test);
    }

    @Transactional
    public StudyTestResponse publishTest(
            Long testId,
            Long ownerUserId
    ) {

        StudyTest test =
                findActiveTest(testId);

        validateOwner(
                test,
                ownerUserId
        );

        if (
                test.getStatus()
                        == TestStatus.PUBLISHED
        ) {

            return toResponse(test);
        }

        List<TestQuestion> questions =
                questionRepository
                        .findByTest_IdOrderByQuestionOrderAsc(
                                testId
                        );

        if (questions.isEmpty()) {

            throw new TestPublishValidationException(
                    "Bộ kiểm tra phải có ít nhất một câu hỏi"
            );
        }

        for (TestQuestion question : questions) {

            Long questionId =
                    question.getId();

            long optionCount =
                    optionRepository
                            .countByQuestion_Id(
                                    questionId
                            );

            if (optionCount < 2) {

                throw new TestPublishValidationException(
                        "Câu hỏi số "
                                + question.getQuestionOrder()
                                + " phải có ít nhất 2 đáp án"
                );
            }

            long correctOptionCount =
                    optionRepository
                            .countByQuestion_IdAndCorrectTrue(
                                    questionId
                            );

            if (correctOptionCount != 1) {

                throw new TestPublishValidationException(
                        "Câu hỏi số "
                                + question.getQuestionOrder()
                                + " phải có đúng 1 đáp án đúng"
                );
            }
        }


        test.setQuestionCount(
                questions.size()
        );

        test.setStatus(
                TestStatus.PUBLISHED
        );

        test.setPublishedAt(
                Instant.now()
        );

        StudyTest savedTest =
                studyTestRepository.save(test);

        return toResponse(savedTest);
    }

    private StudyTest findActiveTest(
            Long testId
    ) {

        return studyTestRepository
                .findByIdAndDeletedAtIsNull(
                        testId
                )
                .orElseThrow(
                        () ->
                                new TestNotFoundException(
                                        testId
                                )
                );
    }

    private void validateOwner(
            StudyTest test,
            Long ownerUserId
    ) {

        if (
                !test.getOwnerUserId()
                        .equals(ownerUserId)
        ) {

            throw new TestAccessDeniedException();
        }
    }

    private String generateUniqueCode() {

        for (
                int attempt = 0;
                attempt
                        < MAX_CODE_GENERATION_ATTEMPTS;
                attempt++
        ) {

            String code =
                    generateRandomCode();

            if (
                    !studyTestRepository
                            .existsByCode(code)
            ) {

                return code;
            }
        }

        throw new IllegalStateException(
                "Không thể tạo mã định danh cho bộ kiểm tra"
        );
    }

    private String generateRandomCode() {

        StringBuilder builder =
                new StringBuilder(
                        CODE_LENGTH
                );

        for (
                int i = 0;
                i < CODE_LENGTH;
                i++
        ) {

            int index =
                    secureRandom.nextInt(
                            CODE_CHARACTERS.length()
                    );

            builder.append(
                    CODE_CHARACTERS.charAt(
                            index
                    )
            );
        }

        return builder.toString();
    }

    /*
     * =========================================================
     * ENTITY → DTO RESPONSE
     * =========================================================
     */

    private StudyTestResponse toResponse(
            StudyTest test
    ) {

        return new StudyTestResponse(
                test.getId(),
                test.getCode(),
                test.getTitle(),
                test.getDescription(),
                test.getDurationSeconds(),
                test.getQuestionCount(),
                test.getStatus(),
                test.isShuffleQuestions(),
                test.isShuffleAnswers(),
                test.isShowResults(),
                test.getPublishedAt(),
                test.getCreatedAt(),
                test.getUpdatedAt()
        );
    }
}