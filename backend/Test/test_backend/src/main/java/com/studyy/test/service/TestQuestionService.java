package com.studyy.test.service;

import com.studyy.test.dto.request.CreateOptionRequest;
import com.studyy.test.dto.request.CreateQuestionRequest;
import com.studyy.test.dto.request.BulkCreateQuestionsRequest;
import com.studyy.test.dto.request.BulkQuestionRequest;
import com.studyy.test.dto.request.BulkOptionRequest;
import com.studyy.test.dto.request.UpdateOptionRequest;
import com.studyy.test.dto.request.UpdateQuestionRequest;
import com.studyy.test.dto.response.OptionResponse;
import com.studyy.test.dto.response.OptionResponse;
import com.studyy.test.dto.response.QuestionResponse;
import com.studyy.test.entity.StudyTest;
import com.studyy.test.entity.TestQuestion;
import com.studyy.test.entity.TestQuestionOption;
import com.studyy.test.enums.TestStatus;
import com.studyy.test.exception.OptionNotFoundException;
import com.studyy.test.exception.QuestionNotFoundException;
import com.studyy.test.exception.TestAccessDeniedException;
import com.studyy.test.exception.TestModificationNotAllowedException;
import com.studyy.test.exception.TestNotFoundException;
import com.studyy.test.repository.StudyTestRepository;
import com.studyy.test.repository.TestQuestionOptionRepository;
import com.studyy.test.repository.TestQuestionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class TestQuestionService {

    private final StudyTestRepository studyTestRepository;

    private final TestQuestionRepository questionRepository;

    private final TestQuestionOptionRepository optionRepository;

    public TestQuestionService(
            StudyTestRepository studyTestRepository,
            TestQuestionRepository questionRepository,
            TestQuestionOptionRepository optionRepository
    ) {
        this.studyTestRepository = studyTestRepository;
        this.questionRepository = questionRepository;
        this.optionRepository = optionRepository;
    }

    @Transactional
    public QuestionResponse addQuestion(
            Long testId,
            Long ownerUserId,
            CreateQuestionRequest request
    ) {
        StudyTest test = getEditableTest(
                testId,
                ownerUserId
        );

        int nextOrder = questionRepository
                .findTopByTest_IdOrderByQuestionOrderDesc(
                        testId
                )
                .map(question ->
                        question.getQuestionOrder() + 1
                )
                .orElse(1);

        TestQuestion question = new TestQuestion();

        question.setTest(test);
        question.setQuestionOrder(nextOrder);
        question.setContent(
                request.content().trim()
        );

        TestQuestion savedQuestion =
                questionRepository.save(question);

        test.setQuestionCount(
                test.getQuestionCount() + 1
        );

        studyTestRepository.save(test);

        return toResponse(savedQuestion);
    }

    @Transactional
    public List<QuestionResponse> addQuestionsBulk(
            Long testId,
            Long ownerUserId,
            BulkCreateQuestionsRequest request
    ) {
        StudyTest test = getEditableTest(testId, ownerUserId);

        if (request == null || request.questions() == null || request.questions().isEmpty()) {
            throw new IllegalArgumentException("Danh sách câu hỏi không được để trống");
        }

        // Validate toàn bộ payload trước khi ghi dữ liệu.
        for (BulkQuestionRequest questionRequest : request.questions()) {
            if (questionRequest == null || questionRequest.content() == null
                    || questionRequest.content().isBlank()) {
                throw new IllegalArgumentException("Nội dung câu hỏi không được để trống");
            }
            if (questionRequest.options() == null || questionRequest.options().size() < 2) {
                throw new IllegalArgumentException("Mỗi câu hỏi phải có ít nhất 2 đáp án");
            }
            for (BulkOptionRequest option : questionRequest.options()) {
                if (option == null || option.content() == null || option.content().isBlank()
                        || option.correct() == null) {
                    throw new IllegalArgumentException("Nội dung và trạng thái đáp án không được để trống");
                }
            }
            long correctCount = questionRequest.options().stream()
                    .filter(option -> Boolean.TRUE.equals(option.correct()))
                    .count();
            if (correctCount != 1) {
                throw new IllegalArgumentException("Mỗi câu hỏi phải có đúng 1 đáp án đúng");
            }
        }

        int nextQuestionOrder = questionRepository
                .findTopByTest_IdOrderByQuestionOrderDesc(testId)
                .map(question -> question.getQuestionOrder() + 1)
                .orElse(1);

        List<QuestionResponse> responses = new ArrayList<>();
        for (BulkQuestionRequest questionRequest : request.questions()) {
            TestQuestion question = new TestQuestion();
            question.setTest(test);
            question.setQuestionOrder(nextQuestionOrder++);
            question.setContent(questionRequest.content().trim());
            TestQuestion savedQuestion = questionRepository.save(question);

            List<OptionResponse> optionResponses = new ArrayList<>();
            int optionOrder = 1;
            for (BulkOptionRequest optionRequest : questionRequest.options()) {
                TestQuestionOption option = new TestQuestionOption();
                option.setQuestion(savedQuestion);
                option.setOptionOrder(optionOrder++);
                option.setContent(optionRequest.content().trim());
                option.setCorrect(optionRequest.correct());
                TestQuestionOption savedOption = optionRepository.save(option);
                optionResponses.add(toOptionResponse(savedOption));
            }

            responses.add(new QuestionResponse(
                    savedQuestion.getId(),
                    savedQuestion.getQuestionOrder(),
                    savedQuestion.getContent(),
                    optionResponses
            ));
        }

        test.setQuestionCount(test.getQuestionCount() + responses.size());
        studyTestRepository.save(test);
        return responses;
    }

    @Transactional
    public QuestionResponse updateQuestion(
            Long testId,
            Long questionId,
            Long ownerUserId,
            UpdateQuestionRequest request
    ) {
        validateOwner(
                findActiveTest(testId),
                ownerUserId
        );

        TestQuestion question =
                findQuestion(testId, questionId);

        if (request.content() != null) {

            String content =
                    request.content().trim();

            if (content.isEmpty()) {
                throw new IllegalArgumentException(
                        "Nội dung câu hỏi không được để trống"
                );
            }

            question.setContent(content);
        }

        return toResponse(
                questionRepository.save(question)
        );
    }

    @Transactional
    public void deleteQuestion(
            Long testId,
            Long questionId,
            Long ownerUserId
    ) {
        StudyTest test = getEditableTest(
                testId,
                ownerUserId
        );

        TestQuestion question =
                findQuestion(testId, questionId);

        questionRepository.delete(question);

        test.setQuestionCount(
                Math.max(
                        0,
                        test.getQuestionCount() - 1
                )
        );

        studyTestRepository.save(test);
    }

    @Transactional
    public OptionResponse addOption(
            Long testId,
            Long questionId,
            Long ownerUserId,
            CreateOptionRequest request
    ) {
        getEditableTest(
                testId,
                ownerUserId
        );

        TestQuestion question =
                findQuestion(testId, questionId);

        if (
                Boolean.TRUE.equals(request.correct())
                        &&
                        optionRepository
                                .findByQuestion_IdAndCorrectTrue(
                                        questionId
                                )
                                .isPresent()
        ) {
            throw new IllegalStateException(
                    "Câu hỏi chỉ được có một đáp án đúng"
            );
        }

        int nextOrder = optionRepository
                .findTopByQuestion_IdOrderByOptionOrderDesc(
                        questionId
                )
                .map(option ->
                        option.getOptionOrder() + 1
                )
                .orElse(1);

        TestQuestionOption option =
                new TestQuestionOption();

        option.setQuestion(question);
        option.setOptionOrder(nextOrder);
        option.setContent(
                request.content().trim()
        );
        option.setCorrect(
                request.correct()
        );

        TestQuestionOption savedOption =
                optionRepository.save(option);

        return toOptionResponse(savedOption);
    }

    @Transactional
    public OptionResponse updateOption(
            Long testId,
            Long questionId,
            Long optionId,
            Long ownerUserId,
            UpdateOptionRequest request
    ) {
        validateOwner(
                findActiveTest(testId),
                ownerUserId
        );

        findQuestion(
                testId,
                questionId
        );

        TestQuestionOption option =
                findOption(
                        questionId,
                        optionId
                );

        if (request.content() != null) {

            String content =
                    request.content().trim();

            if (content.isEmpty()) {
                throw new IllegalArgumentException(
                        "Nội dung đáp án không được để trống"
                );
            }

            option.setContent(content);
        }

        if (request.correct() != null) {

            if (Boolean.TRUE.equals(request.correct())) {

                optionRepository
                        .findByQuestion_IdAndCorrectTrue(
                                questionId
                        )
                        .filter(existing ->
                                !existing.getId()
                                        .equals(optionId)
                        )
                        .ifPresent(existing -> {
                            throw new IllegalStateException(
                                    "Câu hỏi chỉ được có một đáp án đúng"
                            );
                        });
            }

            option.setCorrect(
                    request.correct()
            );
        }

        return toOptionResponse(
                optionRepository.save(option)
        );
    }

    @Transactional
    public void deleteOption(
            Long testId,
            Long questionId,
            Long optionId,
            Long ownerUserId
    ) {
        getEditableTest(
                testId,
                ownerUserId
        );

        findQuestion(
                testId,
                questionId
        );

        TestQuestionOption option =
                findOption(
                        questionId,
                        optionId
                );

        optionRepository.delete(option);
    }

    @Transactional(readOnly = true)
    public List<QuestionResponse> getQuestionsForOwner(
            Long testId,
            Long ownerUserId
    ) {
        StudyTest test =
                findActiveTest(testId);

        validateOwner(
                test,
                ownerUserId
        );

        return questionRepository
                .findByTest_IdOrderByQuestionOrderAsc(
                        testId
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private StudyTest getEditableTest(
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
            throw new TestModificationNotAllowedException();
        }

        return test;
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

    private TestQuestion findQuestion(
            Long testId,
            Long questionId
    ) {
        return questionRepository
                .findByIdAndTest_Id(
                        questionId,
                        testId
                )
                .orElseThrow(
                        () ->
                                new QuestionNotFoundException(
                                        questionId
                                )
                );
    }

    private TestQuestionOption findOption(
            Long questionId,
            Long optionId
    ) {
        return optionRepository
                .findByIdAndQuestion_Id(
                        optionId,
                        questionId
                )
                .orElseThrow(
                        () ->
                                new OptionNotFoundException(
                                        optionId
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

    private QuestionResponse toResponse(
            TestQuestion question
    ) {
        List<OptionResponse> options =
                optionRepository
                        .findByQuestion_IdOrderByOptionOrderAsc(
                                question.getId()
                        )
                        .stream()
                        .map(this::toOptionResponse)
                        .toList();

        return new QuestionResponse(
                question.getId(),
                question.getQuestionOrder(),
                question.getContent(),
                options
        );
    }

    private OptionResponse toOptionResponse(
            TestQuestionOption option
    ) {
        return new OptionResponse(
                option.getId(),
                option.getOptionOrder(),
                option.getContent(),
                option.getCorrect()
        );
    }
}