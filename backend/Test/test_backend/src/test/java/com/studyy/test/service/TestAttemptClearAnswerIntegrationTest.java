package com.studyy.test.service;

import com.studyy.test.dto.request.SaveAnswerRequest;
import com.studyy.test.dto.response.AttemptStartResponse;
import com.studyy.test.entity.StudyTest;
import com.studyy.test.entity.TestQuestion;
import com.studyy.test.entity.TestQuestionOption;
import com.studyy.test.enums.TestStatus;
import com.studyy.test.repository.StudyTestRepository;
import com.studyy.test.repository.TestAttemptAnswerRepository;
import com.studyy.test.repository.TestAttemptRepository;
import com.studyy.test.repository.TestQuestionOptionRepository;
import com.studyy.test.repository.TestQuestionRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TestAttemptClearAnswerIntegrationTest {

    private static final Long USER_ID = 90002L;

    @Autowired
    private TestAttemptService attemptService;

    @Autowired
    private StudyTestRepository studyTestRepository;

    @Autowired
    private TestQuestionRepository questionRepository;

    @Autowired
    private TestQuestionOptionRepository optionRepository;

    @Autowired
    private TestAttemptAnswerRepository answerRepository;

    @Autowired
    private TestAttemptRepository attemptRepository;

    // H2 dung chung giua cac test: don attempt de test dem attempt khac khong bi lech.
    @AfterEach
    void cleanUp() {
        answerRepository.deleteAll();
        attemptRepository.deleteAll();
    }

    @Test
    void clearAnswerRemovesSavedAnswerAndIsIdempotent() {
        StudyTest test = new StudyTest();
        test.setOwnerUserId(70002L);
        test.setCode("C" + UUID.randomUUID().toString().replace("-", "").substring(0, 15));
        test.setTitle("Clear answer test");
        test.setDescription("Test fixture");
        test.setDurationSeconds(600);
        test.setQuestionCount(1);
        test.setStatus(TestStatus.PUBLISHED);
        StudyTest savedTest = studyTestRepository.saveAndFlush(test);

        TestQuestion question = new TestQuestion();
        question.setTest(savedTest);
        question.setQuestionOrder(1);
        question.setContent("Question?");
        TestQuestion savedQuestion = questionRepository.saveAndFlush(question);

        TestQuestionOption option = new TestQuestionOption();
        option.setQuestion(savedQuestion);
        option.setOptionOrder(1);
        option.setContent("A");
        option.setCorrect(true);
        TestQuestionOption savedOption = optionRepository.saveAndFlush(option);

        AttemptStartResponse attempt =
                attemptService.startAttempt(savedTest.getId(), USER_ID);

        attemptService.saveAnswer(
                attempt.attemptId(),
                USER_ID,
                new SaveAnswerRequest(savedQuestion.getId(), savedOption.getId())
        );
        assertTrue(answerRepository
                .findByAttempt_IdAndQuestion_Id(attempt.attemptId(), savedQuestion.getId())
                .isPresent());

        attemptService.clearAnswer(attempt.attemptId(), USER_ID, savedQuestion.getId());
        assertEquals(0, answerRepository
                .findByAttempt_IdOrderByQuestion_QuestionOrderAsc(attempt.attemptId())
                .size());

        // Goi lai khi chua co dap an: khong loi.
        attemptService.clearAnswer(attempt.attemptId(), USER_ID, savedQuestion.getId());
    }
}
