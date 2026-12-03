package com.studyy.test.service;

import com.studyy.test.dto.response.AttemptStartResponse;
import com.studyy.test.entity.StudyTest;
import com.studyy.test.entity.TestQuestion;
import com.studyy.test.enums.TestStatus;
import com.studyy.test.repository.StudyTestRepository;
import com.studyy.test.repository.TestAttemptRepository;
import com.studyy.test.repository.TestQuestionRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TestAttemptConcurrencyIntegrationTest {

    private static final Long USER_ID = 90001L;

    @Autowired
    private TestAttemptService attemptService;

    @Autowired
    private StudyTestRepository studyTestRepository;

    @Autowired
    private TestQuestionRepository questionRepository;

    @Autowired
    private TestAttemptRepository attemptRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private ExecutorService executor;

    @AfterEach
    void tearDown() {
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    @Test
    void concurrentStartRequestsForSameUserAndTestShouldResumeOneAttempt()
            throws Exception {

        StudyTest test = createPublishedTestWithOneQuestion();
        Long testId = test.getId();

        executor = Executors.newFixedThreadPool(2);

        CountDownLatch requestsReady = new CountDownLatch(2);
        CompletableFuture<AttemptStartResponse>[] requests = new CompletableFuture[2];

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        /*
         * Hold the same test-row write lock used by startAttempt().
         * Both service calls must wait until this transaction commits.
         */
        boolean[] bothRequestsWereBlocked = new boolean[1];

        transactionTemplate.executeWithoutResult(status -> {
            StudyTest lockedTest = studyTestRepository
                    .findByIdAndDeletedAtIsNullForUpdate(testId)
                    .orElseThrow();

            assertEquals(testId, lockedTest.getId());

            requests[0] = CompletableFuture.supplyAsync(() -> {
                requestsReady.countDown();
                return attemptService.startAttempt(testId, USER_ID);
            }, executor);

            requests[1] = CompletableFuture.supplyAsync(() -> {
                requestsReady.countDown();
                return attemptService.startAttempt(testId, USER_ID);
            }, executor);

            try {
                assertTrue(
                        requestsReady.await(5, TimeUnit.SECONDS),
                        "Both concurrent requests should start"
                );

                // Give both worker threads time to reach the locked query.
                Thread.sleep(300);

                bothRequestsWereBlocked[0] =
                        !requests[0].isDone() && !requests[1].isDone();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new AssertionError(
                        "Interrupted while coordinating concurrent requests",
                        exception
                );
            }
        });

        AttemptStartResponse first = requests[0].get(10, TimeUnit.SECONDS);
        AttemptStartResponse second = requests[1].get(10, TimeUnit.SECONDS);

        assertTrue(
                bothRequestsWereBlocked[0],
                "Both start requests should wait while the test row is locked"
        );
        assertEquals(
                first.attemptId(),
                second.attemptId(),
                "Concurrent requests should receive the same active attempt"
        );
        assertEquals(
                1,
                attemptRepository.count(),
                "Only one IN_PROGRESS attempt should be created"
        );
    }

    private StudyTest createPublishedTestWithOneQuestion() {
        StudyTest test = new StudyTest();
        test.setOwnerUserId(70001L);
        test.setCode("C" + UUID.randomUUID().toString().replace("-", "").substring(0, 15));
        test.setTitle("Concurrency integration test");
        test.setDescription("Test fixture");
        test.setDurationSeconds(600);
        test.setQuestionCount(1);
        test.setStatus(TestStatus.PUBLISHED);

        StudyTest savedTest = studyTestRepository.saveAndFlush(test);

        TestQuestion question = new TestQuestion();
        question.setTest(savedTest);
        question.setQuestionOrder(1);
        question.setContent("Concurrency test question");

        questionRepository.saveAndFlush(question);

        return savedTest;
    }
}
