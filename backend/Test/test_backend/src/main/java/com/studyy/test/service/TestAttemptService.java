package com.studyy.test.service;

import com.studyy.test.dto.request.SaveAnswerRequest;
import com.studyy.test.dto.response.AttemptAnswerResponse;
import com.studyy.test.dto.response.AttemptResultResponse;
import com.studyy.test.dto.response.AttemptStartResponse;
import com.studyy.test.dto.response.AttemptMineItemResponse;
import com.studyy.test.entity.StudyTest;
import com.studyy.test.entity.TestAttempt;
import com.studyy.test.entity.TestAttemptAnswer;
import com.studyy.test.entity.TestQuestion;
import com.studyy.test.entity.TestQuestionOption;
import com.studyy.test.enums.TestAttemptClosedReason;
import com.studyy.test.enums.TestAttemptStatus;
import com.studyy.test.enums.TestStatus;
import com.studyy.test.exception.AttemptExpiredException;
import com.studyy.test.exception.AttemptNotFoundException;
import com.studyy.test.exception.AttemptNotInProgressException;
import com.studyy.test.exception.AttemptNotSubmittedException;
import com.studyy.test.exception.OptionNotFoundException;
import com.studyy.test.exception.QuestionNotFoundException;
import com.studyy.test.exception.TestNotFoundException;
import com.studyy.test.repository.StudyTestRepository;
import com.studyy.test.repository.TestAttemptAnswerRepository;
import com.studyy.test.repository.TestAttemptRepository;
import com.studyy.test.repository.TestQuestionOptionRepository;
import com.studyy.test.repository.TestQuestionRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class TestAttemptService {

    private final StudyTestRepository studyTestRepository;

    private final TestQuestionRepository questionRepository;

    private final TestQuestionOptionRepository optionRepository;

    private final TestAttemptRepository attemptRepository;

    private final TestAttemptAnswerRepository answerRepository;

    public TestAttemptService(
            StudyTestRepository studyTestRepository,
            TestQuestionRepository questionRepository,
            TestQuestionOptionRepository optionRepository,
            TestAttemptRepository attemptRepository,
            TestAttemptAnswerRepository answerRepository
    ) {
        this.studyTestRepository =
                studyTestRepository;

        this.questionRepository =
                questionRepository;

        this.optionRepository =
                optionRepository;

        this.attemptRepository =
                attemptRepository;

        this.answerRepository =
                answerRepository;
    }

    /*
     * =========================================================
     * START ATTEMPT
     * =========================================================
     */

    @Transactional
    public AttemptStartResponse startAttempt(
            Long testId,
            Long userId
    ) {

        StudyTest test =
                findPublishedTest(testId);

        Instant now =
                Instant.now();

        /*
         * Một user chỉ được có một IN_PROGRESS attempt
         * trên cùng một Test.
         */
        Optional<TestAttempt> activeAttemptOptional =
                attemptRepository
                        .findByTest_IdAndUserIdAndStatus(
                                testId,
                                userId,
                                TestAttemptStatus.IN_PROGRESS
                        );

        if (activeAttemptOptional.isPresent()) {

            TestAttempt activeAttempt =
                    activeAttemptOptional.get();

            /*
             * Nếu attempt cũ vẫn còn thời gian
             * thì resume luôn.
             */
            if (now.isBefore(activeAttempt.getExpiresAt())) {

                return toStartResponse(
                        activeAttempt
                );
            }

            /*
             * Nếu attempt cũ đã hết giờ nhưng DB vẫn
             * đang IN_PROGRESS thì đóng nó trước.
             */
            finalizeAttempt(
                    activeAttempt,
                    TestAttemptClosedReason.TIME_EXPIRED,
                    activeAttempt.getExpiresAt()
            );
        }

        /*
         * Tìm số lần làm gần nhất.
         *
         * Không có lần nào:
         * attemptNo = 1
         *
         * Đã có 1,2,3:
         * attemptNo = 4
         */
        int nextAttemptNo =
                attemptRepository
                        .findTopByTest_IdAndUserIdOrderByAttemptNoDesc(
                                testId,
                                userId
                        )
                        .map(
                                previous ->
                                        previous.getAttemptNo() + 1
                        )
                        .orElse(1);

        int totalQuestions =
                Math.toIntExact(
                        questionRepository.countByTest_Id(
                                testId
                        )
                );

        /*
         * Test PUBLISHED hợp lệ đáng lẽ luôn có câu hỏi.
         * Check thêm để backend an toàn.
         */
        if (totalQuestions <= 0) {

            throw new IllegalStateException(
                    "Bộ kiểm tra không có câu hỏi"
            );
        }

        TestAttempt attempt =
                new TestAttempt();

        attempt.setTest(test);

        attempt.setUserId(userId);

        attempt.setAttemptNo(
                nextAttemptNo
        );

        attempt.setTotalQuestions(
                totalQuestions
        );

        /*
         * expiresAt được backend tính.
         *
         * Client không được tự gửi thời hạn.
         */
        attempt.setExpiresAt(
                now.plusSeconds(
                        test.getDurationSeconds()
                )
        );

        TestAttempt savedAttempt =
                attemptRepository.save(attempt);

        return toStartResponse(
                savedAttempt
        );
    }

    /*
     * =========================================================
     * CLEAR ANSWER (bo chon dap an)
     * =========================================================
     */

    @Transactional
    public void clearAnswer(
            Long attemptId,
            Long userId,
            Long questionId
    ) {

        TestAttempt attempt =
                findOwnedAttempt(
                        attemptId,
                        userId
                );

        validateAttemptInProgress(
                attempt
        );

        if (
                !Instant.now().isBefore(
                        attempt.getExpiresAt()
                )
        ) {
            throw new AttemptExpiredException();
        }

        // Chua tra loi cau nay thi coi nhu da bo chon: idempotent.
        answerRepository
                .findByAttempt_IdAndQuestion_Id(
                        attemptId,
                        questionId
                )
                .ifPresent(answerRepository::delete);
    }

    /*
     * =========================================================
     * SAVE / CHANGE ANSWER
     * =========================================================
     */

    @Transactional
    public AttemptAnswerResponse saveAnswer(
            Long attemptId,
            Long userId,
            SaveAnswerRequest request
    ) {

        TestAttempt attempt =
                findOwnedAttempt(
                        attemptId,
                        userId
                );

        validateAttemptInProgress(
                attempt
        );

        /*
         * Server time là nguồn sự thật.
         */
        Instant now =
                Instant.now();

        if (
                !now.isBefore(
                        attempt.getExpiresAt()
                )
        ) {

            /*
             * Không lưu đáp án đến sau deadline.
             *
             * Client sẽ gọi submit để backend đóng bài
             * với TIME_EXPIRED.
             */
            throw new AttemptExpiredException();
        }

        Long testId =
                attempt.getTest().getId();

        /*
         * Đảm bảo question thực sự thuộc Test
         * đang được làm.
         */
        TestQuestion question =
                questionRepository
                        .findByIdAndTest_Id(
                                request.questionId(),
                                testId
                        )
                        .orElseThrow(
                                () ->
                                        new QuestionNotFoundException(
                                                request.questionId()
                                        )
                        );

        /*
         * Đảm bảo option thuộc đúng question.
         */
        TestQuestionOption selectedOption =
                optionRepository
                        .findByIdAndQuestion_Id(
                                request.selectedOptionId(),
                                question.getId()
                        )
                        .orElseThrow(
                                () ->
                                        new OptionNotFoundException(
                                                request.selectedOptionId()
                                        )
                        );

        /*
         * Một attempt + một question
         * chỉ có một row answer.
         *
         * Nếu chưa có:
         * INSERT
         *
         * Nếu đã có:
         * UPDATE selected option
         */
        TestAttemptAnswer answer =
                answerRepository
                        .findByAttempt_IdAndQuestion_Id(
                                attemptId,
                                question.getId()
                        )
                        .orElseGet(
                                () -> {

                                    TestAttemptAnswer newAnswer =
                                            new TestAttemptAnswer();

                                    newAnswer.setAttempt(
                                            attempt
                                    );

                                    newAnswer.setQuestion(
                                            question
                                    );

                                    return newAnswer;
                                }
                        );

        answer.setSelectedOption(
                selectedOption
        );

        /*
         * Trong lúc làm bài chưa chấm.
         */
        answer.setCorrect(
                null
        );

        answer.setAnsweredAt(
                now
        );

        TestAttemptAnswer savedAnswer =
                answerRepository.save(answer);

        return new AttemptAnswerResponse(
                savedAnswer
                        .getQuestion()
                        .getId(),

                savedAnswer
                        .getSelectedOption()
                        .getId(),

                savedAnswer
                        .getAnsweredAt()
        );
    }

    /*
     * =========================================================
     * SUBMIT ATTEMPT
     * =========================================================
     */

    @Transactional
    public AttemptResultResponse submitAttempt(
            Long attemptId,
            Long userId
    ) {

        TestAttempt attempt =
                findOwnedAttempt(
                        attemptId,
                        userId
                );

        /*
         * Nếu request submit bị retry sau khi đã submit,
         * chỉ trả lại kết quả hiện có.
         */
        if (
                attempt.getStatus()
                        == TestAttemptStatus.SUBMITTED
        ) {

            return toResultResponse(
                    attempt
            );
        }

        Instant now =
                Instant.now();

        /*
         * Nếu user submit trước deadline.
         */
        if (
                now.isBefore(
                        attempt.getExpiresAt()
                )
        ) {

            finalizeAttempt(
                    attempt,
                    TestAttemptClosedReason.USER_SUBMITTED,
                    now
            );
        }

        /*
         * Nếu deadline đã qua.
         *
         * submittedAt dùng expiresAt chứ không dùng "now"
         * để lịch sử thời gian không bị tính dư.
         */
        else {

            finalizeAttempt(
                    attempt,
                    TestAttemptClosedReason.TIME_EXPIRED,
                    attempt.getExpiresAt()
            );
        }

        return toResultResponse(
                attempt
        );
    }

    /*
     * =========================================================
     * GET RESULT
     * =========================================================
     */

    @Transactional(readOnly = true)
    public AttemptResultResponse getResult(
            Long attemptId,
            Long userId
    ) {

        TestAttempt attempt =
                findOwnedAttempt(
                        attemptId,
                        userId
                );

        if (
                attempt.getStatus()
                        != TestAttemptStatus.SUBMITTED
        ) {

            throw new AttemptNotSubmittedException();
        }

        return toResultResponse(
                attempt
        );
    }

    /*
     * =========================================================
     * LIST MY SUBMITTED ATTEMPTS
     * =========================================================
     */

    @Transactional(readOnly = true)
    public Page<AttemptMineItemResponse> getMySubmittedAttempts(
            Long userId,
            Pageable pageable
    ) {
        return attemptRepository
                .findByUserIdAndStatusOrderBySubmittedAtDesc(
                        userId,
                        TestAttemptStatus.SUBMITTED,
                        pageable
                )
                .map(attempt -> new AttemptMineItemResponse(
                        attempt.getId(),
                        attempt.getTest().getId(),
                        attempt.getTest().getTitle(),
                        attempt.getCorrectCount(),
                        attempt.getTotalQuestions(),
                        attempt.getSubmittedAt()
                ));
    }

    /*
     * =========================================================
     * FINALIZE / GRADE
     * =========================================================
     */

    private void finalizeAttempt(
            TestAttempt attempt,
            TestAttemptClosedReason closedReason,
            Instant submittedAt
    ) {

        /*
         * Lấy tất cả answer user đã lưu.
         *
         * Câu không trả lời sẽ không có row.
         */
        List<TestAttemptAnswer> answers =
                answerRepository
                        .findByAttempt_IdOrderByQuestion_QuestionOrderAsc(
                                attempt.getId()
                        );

        int correctCount = 0;

        for (
                TestAttemptAnswer answer : answers
        ) {

            boolean correct =
                    Boolean.TRUE.equals(
                            answer
                                    .getSelectedOption()
                                    .getCorrect()
                    );

            answer.setCorrect(
                    correct
            );

            if (correct) {
                correctCount++;
            }
        }

        /*
         * Hibernate/JPA sẽ update các answer.
         */
        answerRepository.saveAll(
                answers
        );

        attempt.setCorrectCount(
                correctCount
        );

        attempt.setStatus(
                TestAttemptStatus.SUBMITTED
        );

        attempt.setClosedReason(
                closedReason
        );

        attempt.setSubmittedAt(
                submittedAt
        );

        attemptRepository.save(
                attempt
        );
    }

    /*
     * =========================================================
     * FIND ATTEMPT OWNED BY USER
     * =========================================================
     */

    private TestAttempt findOwnedAttempt(
            Long attemptId,
            Long userId
    ) {

        return attemptRepository
                .findByIdAndUserId(
                        attemptId,
                        userId
                )
                .orElseThrow(
                        () ->
                                new AttemptNotFoundException(
                                        attemptId
                                )
                );
    }

    /*
     * =========================================================
     * FIND PUBLIC/PUBLISHED TEST
     * =========================================================
     */

    private StudyTest findPublishedTest(
            Long testId
    ) {

        return studyTestRepository
                .findByIdAndDeletedAtIsNullForUpdate(
                        testId
                )
                .filter(
                        test ->
                                test.getStatus()
                                        == TestStatus.PUBLISHED
                )
                .orElseThrow(
                        () ->
                                new TestNotFoundException(
                                        testId
                                )
                );
    }

    /*
     * =========================================================
     * ATTEMPT STATE VALIDATION
     * =========================================================
     */

    private void validateAttemptInProgress(
            TestAttempt attempt
    ) {

        if (
                attempt.getStatus()
                        != TestAttemptStatus.IN_PROGRESS
        ) {

            throw new AttemptNotInProgressException();
        }
    }

    /*
     * =========================================================
     * RESPONSE MAPPING
     * =========================================================
     */

    private AttemptStartResponse toStartResponse(
            TestAttempt attempt
    ) {

        return new AttemptStartResponse(
                attempt.getId(),
                attempt.getTest().getId(),
                attempt.getAttemptNo(),
                attempt.getTotalQuestions(),
                attempt.getStartedAt(),
                attempt.getExpiresAt()
        );
    }

    private AttemptResultResponse toResultResponse(
            TestAttempt attempt
    ) {

        int correctCount =
                attempt.getCorrectCount();

        int wrongCount =
                attempt.getTotalQuestions()
                        - correctCount;

        return new AttemptResultResponse(
                attempt.getId(),
                attempt.getTest().getId(),
                attempt.getAttemptNo(),
                attempt.getTotalQuestions(),
                correctCount,
                wrongCount,
                attempt.getClosedReason(),
                attempt.getStartedAt(),
                attempt.getSubmittedAt()
        );
    }
}