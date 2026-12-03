package com.studyy.study.service;

import com.studyy.study.dto.StudyGoalRequest;
import com.studyy.study.dto.StudyGoalResponse;
import com.studyy.study.dto.StudyGoalWeekDay;
import com.studyy.study.dto.UpdateStudyGoalRequest;
import com.studyy.study.entity.StudyGoal;
import com.studyy.study.enums.GoalScope;
import com.studyy.study.enums.StudyActivityType;
import com.studyy.study.enums.StudySessionStatus;
import com.studyy.study.exception.StudyGoalNotFoundException;
import com.studyy.study.repository.StudyGoalRepository;
import com.studyy.study.repository.StudySessionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class StudyGoalService {

    private static final int DAYS_IN_WEEK = 7;
    private static final long MAX_DAYS_AHEAD = 366;
    static final int MAX_GOALS_PER_USER = 500;

    private final StudyGoalRepository goalRepository;
    private final StudySessionRepository sessionRepository;

    public StudyGoalService(
            StudyGoalRepository goalRepository,
            StudySessionRepository sessionRepository
    ) {
        this.goalRepository = goalRepository;
        this.sessionRepository = sessionRepository;
    }

    public StudyGoalResponse create(Long userId, StudyGoalRequest request, ZoneId zone) {

        validate(request, zone);

        long targetSeconds = request.targetSeconds() == null ? 0L : request.targetSeconds();
        int targetCount = request.targetCount() == null ? 0 : request.targetCount();

        if (targetSeconds < 0 || targetCount < 0) {
            throw new IllegalArgumentException("Mục tiêu không được âm");
        }

        if (goalRepository.countByUserId(userId) >= MAX_GOALS_PER_USER) {
            throw new IllegalArgumentException(
                    "Mỗi người dùng tối đa " + MAX_GOALS_PER_USER + " mục tiêu");
        }

        boolean duplicated = request.scope() == GoalScope.DAILY
                ? goalRepository.existsByUserIdAndScopeAndGoalDateAndGoalType(
                userId, GoalScope.DAILY, request.goalDate(), request.goalType())
                : goalRepository.existsByUserIdAndScopeAndWeekdayAndGoalType(
                userId, GoalScope.WEEKLY, request.weekday(), request.goalType());

        if (duplicated) {
            throw new IllegalStateException("Mục tiêu này đã tồn tại");
        }

        StudyGoal goal = new StudyGoal();
        goal.setUserId(userId);
        goal.setScope(request.scope());
        goal.setGoalDate(request.goalDate());
        goal.setWeekday(request.weekday());
        goal.setGoalType(request.goalType());
        goal.setTargetSeconds(targetSeconds);
        goal.setTargetCount(targetCount);
        goal.setRepeatInDay(Boolean.TRUE.equals(request.repeatInDay()));

        StudyGoal saved = goalRepository.saveAndFlush(goal);

        return toResponse(saved, referenceDate(saved, zone), zone);
    }

    /** Mục tiêu hiệu lực của một ngày: DAILY ghi đè WEEKLY cùng loại. */
    @Transactional(readOnly = true)
    public List<StudyGoalResponse> getForDate(Long userId, LocalDate date, ZoneId zone) {

        List<StudyGoal> effective = effectiveGoals(
                goalRepository.findByUserIdAndScopeAndGoalDate(userId, GoalScope.DAILY, date),
                goalRepository.findByUserIdAndScopeAndWeekday(
                        userId, GoalScope.WEEKLY, date.getDayOfWeek().getValue())
        );

        List<StudyGoalResponse> result = new ArrayList<>();
        for (StudyGoal goal : effective) {
            result.add(toResponse(goal, date, zone));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<StudyGoalWeekDay> getWeek(Long userId, LocalDate start, ZoneId zone) {

        List<StudyGoal> dailies = goalRepository.findByUserIdAndScopeAndGoalDateBetween(
                userId, GoalScope.DAILY, start, start.plusDays(DAYS_IN_WEEK - 1L));
        List<StudyGoal> weeklies = goalRepository.findByUserIdAndScope(userId, GoalScope.WEEKLY);

        List<StudyGoalWeekDay> week = new ArrayList<>();

        for (int i = 0; i < DAYS_IN_WEEK; i++) {

            LocalDate day = start.plusDays(i);
            int weekday = day.getDayOfWeek().getValue();

            List<StudyGoal> dayDailies = new ArrayList<>();
            for (StudyGoal goal : dailies) {
                if (day.equals(goal.getGoalDate())) {
                    dayDailies.add(goal);
                }
            }

            List<StudyGoal> dayWeeklies = new ArrayList<>();
            for (StudyGoal goal : weeklies) {
                if (goal.getWeekday() != null && goal.getWeekday() == weekday) {
                    dayWeeklies.add(goal);
                }
            }

            List<StudyGoal> effective = effectiveGoals(dayDailies, dayWeeklies);

            long total = 0L;
            for (StudyGoal goal : effective) {
                total += goal.getTargetSeconds();
            }

            week.add(new StudyGoalWeekDay(day, !effective.isEmpty(), total));
        }

        return week;
    }

    public StudyGoalResponse update(
            Long userId,
            Long id,
            UpdateStudyGoalRequest request,
            ZoneId zone
    ) {

        StudyGoal goal = requireGoal(userId, id);

        if (request.targetSeconds() != null) {
            if (request.targetSeconds() < 0) {
                throw new IllegalArgumentException("Thời gian mục tiêu không được âm");
            }
            goal.setTargetSeconds(request.targetSeconds());
        }

        if (request.targetCount() != null) {
            if (request.targetCount() < 0) {
                throw new IllegalArgumentException("Số lượng mục tiêu không được âm");
            }
            goal.setTargetCount(request.targetCount());
        }

        if (request.repeatInDay() != null) {
            goal.setRepeatInDay(request.repeatInDay());
        }

        StudyGoal saved = goalRepository.saveAndFlush(goal);

        return toResponse(saved, referenceDate(saved, zone), zone);
    }

    public void delete(Long userId, Long id) {
        goalRepository.delete(requireGoal(userId, id));
    }

    // ---------------------------------------------------------------- nội bộ

    private StudyGoal requireGoal(Long userId, Long id) {
        return goalRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new StudyGoalNotFoundException("Không tìm thấy mục tiêu"));
    }

    private static void validate(StudyGoalRequest request, ZoneId zone) {

        if (request.goalType() == StudyActivityType.GROUP_STUDY) {
            throw new IllegalArgumentException("Không đặt mục tiêu cho học nhóm");
        }

        if (request.scope() == GoalScope.DAILY) {

            if (request.goalDate() == null) {
                throw new IllegalArgumentException("Mục tiêu theo ngày cần có ngày");
            }

            if (request.weekday() != null) {
                throw new IllegalArgumentException("Mục tiêu theo ngày không có thứ");
            }

            if (request.goalDate().isBefore(LocalDate.now(zone))) {
                throw new IllegalArgumentException("Không đặt mục tiêu cho ngày đã qua");
            }

            if (request.goalDate().isAfter(LocalDate.now(zone).plusDays(MAX_DAYS_AHEAD))) {
                throw new IllegalArgumentException("Chỉ đặt mục tiêu trong vòng 1 năm tới");
            }

            return;
        }

        if (request.goalDate() != null) {
            throw new IllegalArgumentException("Mục tiêu theo tuần không có ngày cụ thể");
        }

        if (request.weekday() == null || request.weekday() < 1 || request.weekday() > 7) {
            throw new IllegalArgumentException("Thứ phải từ 1 (thứ 2) đến 7 (chủ nhật)");
        }
    }

    private static List<StudyGoal> effectiveGoals(
            List<StudyGoal> dailies,
            List<StudyGoal> weeklies
    ) {

        List<StudyGoal> result = new ArrayList<>(dailies);

        Set<StudyActivityType> overridden = new HashSet<>();
        for (StudyGoal goal : dailies) {
            overridden.add(goal.getGoalType());
        }

        for (StudyGoal goal : weeklies) {
            if (!overridden.contains(goal.getGoalType())) {
                result.add(goal);
            }
        }

        result.sort(Comparator.comparing(StudyGoal::getGoalType));
        return result;
    }

    /** Ngày dùng để tính tiến độ khi vừa tạo/sửa: ngày của DAILY, hoặc lần gần nhất của WEEKLY. */
    private static LocalDate referenceDate(StudyGoal goal, ZoneId zone) {

        if (goal.getScope() == GoalScope.DAILY) {
            return goal.getGoalDate();
        }

        LocalDate today = LocalDate.now(zone);
        int diff = goal.getWeekday() - today.getDayOfWeek().getValue();
        return today.plusDays(diff >= 0 ? diff : diff + DAYS_IN_WEEK);
    }

    private StudyGoalResponse toResponse(StudyGoal goal, LocalDate day, ZoneId zone) {

        long progress = sessionRepository.sumCompletedSeconds(
                goal.getUserId(),
                goal.getGoalType(),
                StudySessionStatus.COMPLETED,
                day.atStartOfDay(zone).toInstant(),
                day.plusDays(1).atStartOfDay(zone).toInstant()
        );

        return new StudyGoalResponse(
                goal.getId(),
                goal.getScope(),
                goal.getGoalDate(),
                goal.getWeekday(),
                goal.getGoalType(),
                goal.getTargetSeconds(),
                goal.getTargetCount(),
                goal.isRepeatInDay(),
                progress
        );
    }
}
