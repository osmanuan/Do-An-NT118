package com.studyy.study.service;

import com.studyy.study.dto.DeviceEventRequest;
import com.studyy.study.dto.DeviceSyncMapping;
import com.studyy.study.dto.DeviceSyncRequest;
import com.studyy.study.dto.DeviceSyncResponse;
import com.studyy.study.dto.ScheduleEventRequest;
import com.studyy.study.dto.ScheduleEventResponse;
import com.studyy.study.entity.ScheduleEvent;
import com.studyy.study.enums.ScheduleRecurrence;
import com.studyy.study.enums.ScheduleSource;
import com.studyy.study.exception.ScheduleEventNotFoundException;
import com.studyy.study.repository.ScheduleEventRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;

@Service
@Transactional
public class ScheduleEventService {

    static final int MAX_CUSTOM_DATES = 400;
    static final long MAX_RANGE_DAYS = 92;
    static final int MAX_SYNC_EVENTS = 500;
    static final int MAX_EVENTS_PER_USER = 5000;

    private static final Instant MIN_TIME = Instant.parse("1970-01-01T00:00:00Z");
    private static final Instant MAX_TIME = Instant.parse("2100-01-01T00:00:00Z");

    private final ScheduleEventRepository repository;

    public ScheduleEventService(ScheduleEventRepository repository) {
        this.repository = repository;
    }

    /** PUT idempotent theo id do client sinh; id của user khác thì 404. */
    public ScheduleEventResponse upsert(Long userId, UUID id, ScheduleEventRequest request) {

        validate(request);

        ScheduleEvent event = repository.findById(id).orElse(null);

        if (event != null && !event.getUserId().equals(userId)) {
            throw new ScheduleEventNotFoundException("Không tìm thấy sự kiện");
        }

        if (event == null || event.getDeletedAt() != null) {
            checkQuota(userId, 1);
        }

        if (event == null) {
            event = new ScheduleEvent();
            event.setId(id);
            event.setUserId(userId);
            event.setSource(ScheduleSource.APP);
        }

        apply(event, request);
        event.setDeletedAt(null);

        return toResponse(repository.saveAndFlush(event));
    }

    /** Xoá mềm; gọi lại hoặc id không tồn tại vẫn thành công. */
    public void delete(Long userId, UUID id) {

        Optional<ScheduleEvent> found = repository.findById(id);

        if (found.isEmpty()) {
            return;
        }

        ScheduleEvent event = found.get();

        if (!event.getUserId().equals(userId)) {
            throw new ScheduleEventNotFoundException("Không tìm thấy sự kiện");
        }

        if (event.getDeletedAt() == null) {
            event.setDeletedAt(Instant.now());
            repository.saveAndFlush(event);
        }
    }

    @Transactional(readOnly = true)
    public List<ScheduleEventResponse> list(Long userId, Instant from, Instant to) {

        if (from == null || to == null || !to.isAfter(from)) {
            throw new IllegalArgumentException("Khoảng thời gian không hợp lệ");
        }

        if (Duration.between(from, to).toDays() > MAX_RANGE_DAYS) {
            throw new IllegalArgumentException(
                    "Khoảng thời gian tối đa " + MAX_RANGE_DAYS + " ngày");
        }

        List<ScheduleEventResponse> result = new ArrayList<>();
        for (ScheduleEvent event : repository.findVisible(userId, from, to)) {
            result.add(toResponse(event));
        }
        return result;
    }

    /** Đồng bộ hàng loạt từ lịch thiết bị, upsert theo (user, DEVICE, externalId). */
    public DeviceSyncResponse sync(Long userId, DeviceSyncRequest request) {

        List<DeviceEventRequest> events =
                request.events() == null ? List.of() : request.events();
        List<String> deletedIds =
                request.deletedExternalIds() == null ? List.of() : request.deletedExternalIds();

        if (events.size() > MAX_SYNC_EVENTS || deletedIds.size() > MAX_SYNC_EVENTS) {
            throw new IllegalArgumentException(
                    "Mỗi lần đồng bộ tối đa " + MAX_SYNC_EVENTS + " sự kiện");
        }

        List<DeviceSyncMapping> mappings = new ArrayList<>();
        long alive = repository.countByUserIdAndDeletedAtIsNull(userId);

        for (DeviceEventRequest item : events) {

            if (item == null || item.event() == null
                    || item.externalId() == null || item.externalId().isBlank()) {
                throw new IllegalArgumentException("Sự kiện đồng bộ thiếu externalId hoặc nội dung");
            }

            validate(item.event());

            ScheduleEvent event = repository
                    .findByUserIdAndSourceAndExternalId(
                            userId, ScheduleSource.DEVICE, item.externalId())
                    .orElse(null);

            if (event == null || event.getDeletedAt() != null) {
                if (alive >= MAX_EVENTS_PER_USER) {
                    throw new IllegalArgumentException(
                            "Mỗi người dùng tối đa " + MAX_EVENTS_PER_USER + " sự kiện");
                }
                alive++;
            }

            if (event == null) {
                event = new ScheduleEvent();
                event.setId(UUID.randomUUID());
                event.setUserId(userId);
                event.setSource(ScheduleSource.DEVICE);
                event.setExternalId(item.externalId());
            }

            apply(event, item.event());
            event.setDeletedAt(null);

            ScheduleEvent saved = repository.saveAndFlush(event);
            mappings.add(new DeviceSyncMapping(item.externalId(), saved.getId()));
        }

        int deleted = 0;

        for (String externalId : deletedIds) {

            Optional<ScheduleEvent> found = repository.findByUserIdAndSourceAndExternalId(
                    userId, ScheduleSource.DEVICE, externalId);

            if (found.isPresent() && found.get().getDeletedAt() == null) {
                found.get().setDeletedAt(Instant.now());
                repository.saveAndFlush(found.get());
                deleted++;
            }
        }

        return new DeviceSyncResponse(mappings, deleted);
    }

    // ---------------------------------------------------------------- nội bộ

    private void checkQuota(Long userId, int adding) {
        if (repository.countByUserIdAndDeletedAtIsNull(userId) + adding > MAX_EVENTS_PER_USER) {
            throw new IllegalArgumentException(
                    "Mỗi người dùng tối đa " + MAX_EVENTS_PER_USER + " sự kiện");
        }
    }

    private static void validate(ScheduleEventRequest request) {

        if (request.title() == null || request.title().isBlank()) {
            throw new IllegalArgumentException("Tiêu đề sự kiện không được để trống");
        }

        if (request.startAt() == null || request.endAt() == null
                || !request.endAt().isAfter(request.startAt())) {
            throw new IllegalArgumentException("Thời gian kết thúc phải sau thời gian bắt đầu");
        }

        if (request.startAt().isBefore(MIN_TIME) || request.endAt().isAfter(MAX_TIME)) {
            throw new IllegalArgumentException("Thời gian sự kiện phải trong khoảng năm 1970 đến 2100");
        }

        boolean hasDates = request.customDates() != null && !request.customDates().isEmpty();

        if (request.recurrence() == ScheduleRecurrence.CUSTOM
                && !hasDates
                && (request.weekdays() == null || request.weekdays().isEmpty())) {
            throw new IllegalArgumentException("Lặp tuỳ chỉnh cần ít nhất một thứ hoặc một ngày");
        }

        if (hasDates) {
            if (request.customDates().size() > MAX_CUSTOM_DATES) {
                throw new IllegalArgumentException(
                        "Tối đa " + MAX_CUSTOM_DATES + " ngày cụ thể cho mỗi sự kiện");
            }
            for (LocalDate date : request.customDates()) {
                if (date == null || date.getYear() < 1970 || date.getYear() > 2100) {
                    throw new IllegalArgumentException("Ngày cụ thể phải trong khoảng năm 1970 đến 2100");
                }
            }
        }

        if (request.weekdays() != null) {
            for (Integer day : request.weekdays()) {
                if (day == null || day < 1 || day > 7) {
                    throw new IllegalArgumentException(
                            "Thứ phải từ 1 (thứ 2) đến 7 (chủ nhật)");
                }
            }
        }
    }

    private static void apply(ScheduleEvent event, ScheduleEventRequest request) {

        ScheduleRecurrence recurrence =
                request.recurrence() == null ? ScheduleRecurrence.NONE : request.recurrence();

        event.setTitle(request.title().trim());
        event.setNote(request.note());
        event.setStartAt(request.startAt());
        event.setEndAt(request.endAt());
        event.setColorKey(request.colorKey() == null ? 0 : request.colorKey());
        event.setRecurrence(recurrence);
        event.setWeekdays(recurrence == ScheduleRecurrence.CUSTOM
                ? joinWeekdays(request.weekdays())
                : "");
        event.setCustomDates(recurrence == ScheduleRecurrence.CUSTOM
                ? joinDates(request.customDates())
                : "");
        event.setReminderMinutes(request.reminderMinutes());
    }

    private static String joinDates(List<LocalDate> dates) {

        if (dates == null || dates.isEmpty()) {
            return "";
        }

        StringBuilder out = new StringBuilder();
        for (LocalDate date : new TreeSet<>(dates)) {
            if (out.length() > 0) {
                out.append(',');
            }
            out.append(date);
        }
        return out.toString();
    }

    private static List<LocalDate> splitDates(String text) {

        List<LocalDate> dates = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return dates;
        }

        for (String part : text.split(",")) {
            dates.add(LocalDate.parse(part.trim()));
        }
        return dates;
    }

    private static String joinWeekdays(List<Integer> weekdays) {

        if (weekdays == null || weekdays.isEmpty()) {
            return "";
        }

        StringBuilder out = new StringBuilder();
        for (Integer day : new TreeSet<>(weekdays)) {
            if (out.length() > 0) {
                out.append(',');
            }
            out.append(day);
        }
        return out.toString();
    }

    private static List<Integer> splitWeekdays(String text) {

        List<Integer> days = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return days;
        }

        for (String part : text.split(",")) {
            days.add(Integer.parseInt(part.trim()));
        }
        return days;
    }

    private static ScheduleEventResponse toResponse(ScheduleEvent event) {
        return new ScheduleEventResponse(
                event.getId(),
                event.getTitle(),
                event.getNote(),
                event.getStartAt(),
                event.getEndAt(),
                event.getColorKey(),
                event.getRecurrence(),
                splitWeekdays(event.getWeekdays()),
                splitDates(event.getCustomDates()),
                event.getReminderMinutes(),
                event.getSource(),
                event.getExternalId(),
                event.getUpdatedAt()
        );
    }
}
