package com.studyy.study.dto;

import com.studyy.study.enums.StudyActivityType;
import com.studyy.study.enums.StudyClosedReason;
import com.studyy.study.enums.StudySessionStatus;

import java.time.Instant;

/**
 * Trang thai mot phien hoc.
 *
 * <p>Quy uoc quan trong: {@code totalActiveSeconds} la tong thoi gian hoc
 * <b>da bao gom</b> segment dang mo, do SERVER tinh. Client khong duoc tu
 * cong them {@code now - currentSegmentStartedAt} bang dong ho dien thoai,
 * vi nhu vay chi can chinh gio may la so lieu sai.
 *
 * <p>Client chi can:
 * <pre>
 *   hienThi = totalActiveSeconds + (now - serverTime)   // dong ho may chi de tick
 * </pre>
 * va dinh ky goi lai API (hoac heartbeat) de dong bo lai moc {@code serverTime}.
 */
public record StudySessionResponse(

        Long sessionId,

        StudyActivityType activityType,

        StudySessionStatus status,

        Instant startedAt,

        Instant endedAt,

        /** Tong giay hoc hieu luc, DA bao gom segment dang mo. */
        Long totalActiveSeconds,

        /** So giay cua segment dang mo (0 neu khong hoc). */
        Long currentSegmentSeconds,

        /** Moc bat dau segment dang mo, null neu khong o trang thai STUDYING. */
        Instant currentSegmentStartedAt,

        /** Gio phia server tai thoi diem tra response — dung lam moc cho client. */
        Instant serverTime,

        /** Lan heartbeat cuoi cung, null neu client chua gui. */
        Instant lastHeartbeatAt,

        /** Duong nao da dong phien, null khi phien con hieu luc. */
        StudyClosedReason closedReason
) {
}
