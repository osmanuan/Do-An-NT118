package com.studyy.study.scheduler;

import com.studyy.study.service.StudySessionService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Job quet phien hoc treo.
 *
 * <p>Khong co job nay thi mot phien bi bo quen (app bi kill, het pin, mat
 * mang) se nam o trang thai STUDYING vinh vien: unique index
 * {@code uq_study_sessions_one_active_per_user} chan user bat dau phien moi,
 * va thoi gian hoc chi duoc chot khi nao client tinh co goi lai.
 *
 * <p>Job chi dong khi da qua {@code app.study.heartbeat-timeout-seconds}
 * ke tu heartbeat cuoi, va phan thoi gian duoc cong them bi chan boi
 * {@code heartbeat-grace-seconds}.
 */
@Component
public class StaleSessionSweeper {

    private static final Logger log =
            LoggerFactory.getLogger(StaleSessionSweeper.class);

    private final StudySessionService studySessionService;

    public StaleSessionSweeper(StudySessionService studySessionService) {
        this.studySessionService = studySessionService;
    }

    @Scheduled(
            fixedDelayString = "${app.study.reap-interval-ms:60000}",
            initialDelayString = "${app.study.reap-interval-ms:60000}"
    )
    public void reap() {

        try {

            int closed = studySessionService.reapStaleSessions();

            if (closed > 0) {
                log.info("Đã đóng {} phiên học treo", closed);
            }

        } catch (RuntimeException ex) {

            // Khong duoc de job chet vinh vien chi vi mot lan loi DB.
            log.error("Quét phiên học treo thất bại", ex);
        }
    }
}
