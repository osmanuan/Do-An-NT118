package com.studyy.test.service;

import com.studyy.test.dto.request.UpdateOptionRequest;
import com.studyy.test.dto.request.UpdateQuestionRequest;
import com.studyy.test.dto.request.UpdateTestRequest;
import com.studyy.test.dto.response.PublicTestDetailResponse;
import com.studyy.test.dto.response.QuestionResponse;
import com.studyy.test.dto.response.StudyTestResponse;
import com.studyy.test.dto.response.TestSummaryResponse;
import com.studyy.test.entity.StudyTest;
import com.studyy.test.entity.TestQuestion;
import com.studyy.test.entity.TestQuestionOption;
import com.studyy.test.enums.TestStatus;
import com.studyy.test.repository.StudyTestRepository;
import com.studyy.test.repository.TestQuestionOptionRepository;
import com.studyy.test.repository.TestQuestionRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TestOptionsIntegrationTest {

    private static final Long OWNER_ID = 70010L;

    @Autowired
    private StudyTestService testService;

    @Autowired
    private PublicTestService publicService;

    @Autowired
    private TestQuestionService questionService;

    @Autowired
    private StudyTestRepository studyTestRepository;

    @Autowired
    private TestQuestionRepository questionRepository;

    @Autowired
    private TestQuestionOptionRepository optionRepository;

    private StudyTest savePublished(String title) {
        StudyTest test = new StudyTest();
        test.setOwnerUserId(OWNER_ID);
        test.setCode("O" + UUID.randomUUID().toString().replace("-", "").substring(0, 15).toUpperCase());
        test.setTitle(title);
        test.setDescription("Fixture");
        test.setDurationSeconds(600);
        test.setQuestionCount(1);
        test.setStatus(TestStatus.PUBLISHED);
        test.setPublishedAt(Instant.now());
        return studyTestRepository.saveAndFlush(test);
    }

    @Test
    void publishedTestAppearsInSearchWithDefaultOptions() {
        String key = "zq" + UUID.randomUUID().toString().substring(0, 8);
        StudyTest pub = savePublished(key + " public");

        var page = publicService.searchByTitle(key, PageRequest.of(0, 10));
        assertEquals(1, page.getTotalElements());
        TestSummaryResponse found = page.getContent().get(0);
        assertEquals(pub.getId(), found.id());
        assertFalse(found.shuffleQuestions());
        assertFalse(found.shuffleAnswers());
        assertTrue(found.showResults());

        PublicTestDetailResponse byCode = publicService.getByCode(pub.getCode());
        assertEquals(pub.getId(), byCode.id());
        assertEquals(pub.getId(), publicService.getById(pub.getId()).id());
    }

    @Test
    void updateAppliesOptionsWhenPublishedAndNullMeansUnchanged() {
        StudyTest test = savePublished("Options");

        StudyTestResponse updated = testService.updateTest(
                test.getId(), OWNER_ID,
                new UpdateTestRequest(null, null, null, true, true, false)
        );
        assertTrue(updated.shuffleQuestions());
        assertTrue(updated.shuffleAnswers());
        assertFalse(updated.showResults());

        // null = khong doi
        StudyTestResponse unchanged = testService.updateTest(
                test.getId(), OWNER_ID,
                new UpdateTestRequest("New title", null, null, null, null, null)
        );
        assertEquals("New title", unchanged.title());
        assertTrue(unchanged.shuffleQuestions());
        assertFalse(unchanged.showResults());
    }

    @Test
    void updateQuestionAndOptionAllowedWhenPublished() {
        StudyTest test = savePublished("Edit published");

        TestQuestion question = new TestQuestion();
        question.setTest(test);
        question.setQuestionOrder(1);
        question.setContent("Old?");
        question = questionRepository.saveAndFlush(question);

        TestQuestionOption option = new TestQuestionOption();
        option.setQuestion(question);
        option.setOptionOrder(1);
        option.setContent("A");
        option.setCorrect(false);
        option = optionRepository.saveAndFlush(option);

        QuestionResponse q = questionService.updateQuestion(
                test.getId(), question.getId(), OWNER_ID,
                new UpdateQuestionRequest("New?")
        );
        assertEquals("New?", q.content());

        var o = questionService.updateOption(
                test.getId(), question.getId(), option.getId(), OWNER_ID,
                new UpdateOptionRequest("B", true)
        );
        assertEquals("B", o.content());
    }
}
