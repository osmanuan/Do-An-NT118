package com.studyy.study.service;

import com.studyy.study.dto.DeviceEventRequest;
import com.studyy.study.dto.DeviceSyncRequest;
import com.studyy.study.dto.DeviceSyncResponse;
import com.studyy.study.dto.ScheduleEventRequest;
import com.studyy.study.dto.ScheduleEventResponse;
import com.studyy.study.enums.ScheduleRecurrence;
import com.studyy.study.exception.ScheduleEventNotFoundException;
import com.studyy.study.repository.ScheduleEventRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ScheduleEventServiceTest {

    private static final Long USER = 7001L;
    private static final Long OTHER = 7002L;
    private static final Instant T0 = Instant.parse("2026-12-01T01:00:00Z");

    @Autowired
    private ScheduleEventService service;

    @Autowired
    private ScheduleEventRepository repository;

    @BeforeEach
    void cleanUp() {
        repository.deleteAll();
    }

    private static ScheduleEventRequest request(String title, Instant start, Instant end) {
        return new ScheduleEventRequest(
                title, null, start, end, 0, ScheduleRecurrence.NONE, List.of(), List.of(), null);
    }

    private static ScheduleEventRequest recurring(
            Instant start, ScheduleRecurrence recurrence, List<Integer> weekdays) {
        return new ScheduleEventRequest(
                "lap", null, start, start.plusSeconds(3600), 0, recurrence, weekdays,
                List.of(), null);
    }

    private static ScheduleEventRequest onDates(Instant start, List<LocalDate> dates) {
        return new ScheduleEventRequest(
                "ngay cu the", null, start, start.plusSeconds(3600), 0,
                ScheduleRecurrence.CUSTOM, List.of(), dates, null);
    }

    @Test
    @DisplayName("CUSTOM voi ngay cu the: luu, sap tang dan, bo trung va tra lai du")
    void customDatesRoundTrip() {

        UUID id = UUID.randomUUID();
        LocalDate a = LocalDate.of(2026, 11, 20);
        LocalDate b = LocalDate.of(2026, 12, 3);

        ScheduleEventResponse saved =
                service.upsert(USER, id, onDates(T0, List.of(b, a, b)));

        assertEquals(List.of(a, b), saved.customDates());
        assertEquals(List.of(), saved.weekdays());
    }

    @Test
    @DisplayName("CUSTOM khong co thu lan ngay cu the bi tu choi")
    void customWithoutAnythingRejected() {

        assertThrows(IllegalArgumentException.class, () ->
                service.upsert(USER, UUID.randomUUID(),
                        recurring(T0, ScheduleRecurrence.CUSTOM, List.of())));
    }

    @Test
    @DisplayName("Doi tu CUSTOM sang kieu khac thi xoa ngay cu the")
    void customDatesClearedWhenNotCustom() {

        UUID id = UUID.randomUUID();
        service.upsert(USER, id, onDates(T0, List.of(LocalDate.of(2026, 11, 20))));

        ScheduleEventResponse updated =
                service.upsert(USER, id, recurring(T0, ScheduleRecurrence.DAILY, List.of()));

        assertEquals(List.of(), updated.customDates());
    }

    // ----------------------------------------------------------- upsert

    @Test
    @DisplayName("PUT cung id: lan dau tao, lan sau sua, khong sinh ban ghi thua")
    void upsertCreatesThenUpdates() {

        UUID id = UUID.randomUUID();

        ScheduleEventResponse created =
                service.upsert(USER, id, request("Hoc toan", T0, T0.plusSeconds(3600)));
        ScheduleEventResponse updated =
                service.upsert(USER, id, request("Hoc ly", T0, T0.plusSeconds(7200)));

        assertEquals(id, created.id());
        assertEquals(id, updated.id());
        assertEquals("Hoc ly", updated.title());
        assertEquals(1, repository.count());
    }

    @Test
    @DisplayName("thoi gian ngoai 1970-2100 va vuot han muc su kien -> IllegalArgumentException")
    void rejectsExtremeTimesAndPerUserLimit() {

        Instant farFuture = Instant.parse("2200-01-01T00:00:00Z");
        assertThrows(IllegalArgumentException.class, () -> service.upsert(
                USER, UUID.randomUUID(), request("x", farFuture, farFuture.plusSeconds(60))));

        for (int i = 0; i < ScheduleEventService.MAX_EVENTS_PER_USER; i++) {
            service.upsert(USER, UUID.randomUUID(), request("e" + i, T0, T0.plusSeconds(60)));
        }
        assertThrows(IllegalArgumentException.class, () -> service.upsert(
                USER, UUID.randomUUID(), request("thua", T0, T0.plusSeconds(60))));
        service.upsert(OTHER, UUID.randomUUID(), request("van tao duoc", T0, T0.plusSeconds(60)));
    }

    @Test
    @DisplayName("ket thuc khong sau bat dau -> IllegalArgumentException")
    void endMustBeAfterStart() {

        assertThrows(IllegalArgumentException.class, () -> service.upsert(
                USER, UUID.randomUUID(), request("x", T0, T0)));
        assertThrows(IllegalArgumentException.class, () -> service.upsert(
                USER, UUID.randomUUID(), request("x", T0, T0.minusSeconds(1))));
    }

    @Test
    @DisplayName("thu ngoai 1..7 bi tu choi")
    void weekdaysMustBeInRange() {

        assertThrows(IllegalArgumentException.class, () -> service.upsert(
                USER, UUID.randomUUID(),
                recurring(T0, ScheduleRecurrence.CUSTOM, List.of(0))));
        assertThrows(IllegalArgumentException.class, () -> service.upsert(
                USER, UUID.randomUUID(),
                recurring(T0, ScheduleRecurrence.CUSTOM, List.of(8))));
    }

    @Test
    @DisplayName("CUSTOM luu thu da sap xep va khong trung")
    void customWeekdaysAreNormalized() {

        ScheduleEventResponse response = service.upsert(
                USER, UUID.randomUUID(),
                recurring(T0, ScheduleRecurrence.CUSTOM, List.of(5, 1, 5, 3)));

        assertEquals(List.of(1, 3, 5), response.weekdays());
    }

    @Test
    @DisplayName("id cua user khac -> khong tim thay, khong bi ghi de")
    void otherUsersEventIsNotFound() {

        UUID id = UUID.randomUUID();
        service.upsert(OTHER, id, request("cua nguoi khac", T0, T0.plusSeconds(60)));

        assertThrows(ScheduleEventNotFoundException.class, () -> service.upsert(
                USER, id, request("chiem", T0, T0.plusSeconds(60))));
        assertThrows(ScheduleEventNotFoundException.class,
                () -> service.delete(USER, id));

        assertEquals("cua nguoi khac", repository.findById(id).orElseThrow().getTitle());
    }

    // ----------------------------------------------------------- delete

    @Test
    @DisplayName("xoa mem: khong con trong danh sach, goi lai hoac id la van thanh cong")
    void deleteIsSoftAndIdempotent() {

        UUID id = UUID.randomUUID();
        service.upsert(USER, id, request("a", T0, T0.plusSeconds(60)));

        service.delete(USER, id);
        service.delete(USER, id);
        service.delete(USER, UUID.randomUUID());

        assertTrue(service.list(USER, T0.minusSeconds(60), T0.plusSeconds(600)).isEmpty());
        assertNotNull(repository.findById(id).orElseThrow().getDeletedAt());
    }

    @Test
    @DisplayName("PUT lai id da xoa -> hoi sinh su kien")
    void upsertRevivesDeletedEvent() {

        UUID id = UUID.randomUUID();
        service.upsert(USER, id, request("a", T0, T0.plusSeconds(60)));
        service.delete(USER, id);

        service.upsert(USER, id, request("a2", T0, T0.plusSeconds(60)));

        assertEquals(1, service.list(USER, T0.minusSeconds(60), T0.plusSeconds(600)).size());
    }

    // ------------------------------------------------------------- list

    @Test
    @DisplayName("loc theo khoang: su kien lap bat dau truoc khoang van tra ve")
    void listFiltersByRange() {

        Instant from = T0.plus(Duration.ofDays(10));
        Instant to = from.plus(Duration.ofDays(7));

        service.upsert(USER, UUID.randomUUID(),
                request("trong", from.plusSeconds(3600), from.plusSeconds(7200)));
        service.upsert(USER, UUID.randomUUID(),
                request("truoc", T0, T0.plusSeconds(3600)));
        service.upsert(USER, UUID.randomUUID(),
                request("sau", to.plusSeconds(60), to.plusSeconds(3600)));
        service.upsert(USER, UUID.randomUUID(),
                recurring(T0, ScheduleRecurrence.WEEKLY, List.of()));
        service.upsert(USER, UUID.randomUUID(),
                recurring(to.plusSeconds(60), ScheduleRecurrence.DAILY, List.of()));
        service.upsert(OTHER, UUID.randomUUID(),
                request("khac user", from.plusSeconds(60), from.plusSeconds(120)));

        List<String> titles = service.list(USER, from, to).stream()
                .map(ScheduleEventResponse::title).toList();

        assertEquals(2, titles.size());
        assertTrue(titles.contains("trong"));
        assertTrue(titles.contains("lap"));
    }

    @Test
    @DisplayName("khoang thoi gian sai hoac qua dai bi tu choi")
    void listRejectsBadRange() {

        assertThrows(IllegalArgumentException.class,
                () -> service.list(USER, T0, T0));
        assertThrows(IllegalArgumentException.class,
                () -> service.list(USER, T0, T0.plus(Duration.ofDays(400))));
    }

    // ------------------------------------------------------------- sync

    private static DeviceEventRequest device(String externalId, String title) {
        return new DeviceEventRequest(
                externalId, request(title, T0, T0.plusSeconds(3600)));
    }

    @Test
    @DisplayName("sync theo externalId: lap lai khong nhan doi, cap nhat noi dung")
    void syncIsIdempotentPerExternalId() {

        DeviceSyncResponse first = service.sync(USER,
                new DeviceSyncRequest(List.of(device("42", "v1")), List.of()));
        DeviceSyncResponse second = service.sync(USER,
                new DeviceSyncRequest(List.of(device("42", "v2")), List.of()));

        assertEquals(1, first.mappings().size());
        assertEquals("42", first.mappings().get(0).externalId());
        assertEquals(first.mappings().get(0).id(), second.mappings().get(0).id());
        assertEquals(1, repository.count());
        assertEquals("v2", repository.findById(second.mappings().get(0).id())
                .orElseThrow().getTitle());
    }

    @Test
    @DisplayName("cung externalId cua hai user la hai su kien rieng")
    void syncIsScopedPerUser() {

        service.sync(USER, new DeviceSyncRequest(List.of(device("42", "a")), List.of()));
        service.sync(OTHER, new DeviceSyncRequest(List.of(device("42", "b")), List.of()));

        assertEquals(2, repository.count());
    }

    @Test
    @DisplayName("sync xoa theo externalId, va su kien tro lai thi hoi sinh")
    void syncDeletesAndRevives() {

        service.sync(USER, new DeviceSyncRequest(List.of(device("42", "a")), List.of()));

        DeviceSyncResponse deleted = service.sync(USER,
                new DeviceSyncRequest(List.of(), List.of("42", "khong-co")));

        assertEquals(1, deleted.deleted());
        assertTrue(service.list(USER, T0.minusSeconds(60), T0.plusSeconds(600)).isEmpty());

        service.sync(USER, new DeviceSyncRequest(List.of(device("42", "a")), List.of()));
        assertEquals(1, service.list(USER, T0.minusSeconds(60), T0.plusSeconds(600)).size());
    }

    @Test
    @DisplayName("sync qua 500 su kien bi tu choi")
    void syncRejectsOversizedBatch() {

        List<DeviceEventRequest> many = new java.util.ArrayList<>();
        for (int i = 0; i < 501; i++) {
            many.add(device("e" + i, "x"));
        }

        assertThrows(IllegalArgumentException.class, () -> service.sync(
                USER, new DeviceSyncRequest(many, List.of())));
    }
}
