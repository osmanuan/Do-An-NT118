package com.studyy.study.repository;

import com.studyy.study.entity.StudyGoal;
import com.studyy.study.enums.GoalScope;
import com.studyy.study.enums.StudyActivityType;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StudyGoalRepository extends JpaRepository<StudyGoal, Long> {

    long countByUserId(Long userId);

    Optional<StudyGoal> findByIdAndUserId(Long id, Long userId);

    List<StudyGoal> findByUserIdAndScopeAndGoalDate(
            Long userId, GoalScope scope, LocalDate goalDate);

    List<StudyGoal> findByUserIdAndScopeAndWeekday(
            Long userId, GoalScope scope, Integer weekday);

    List<StudyGoal> findByUserIdAndScopeAndGoalDateBetween(
            Long userId, GoalScope scope, LocalDate from, LocalDate to);

    List<StudyGoal> findByUserIdAndScope(Long userId, GoalScope scope);

    boolean existsByUserIdAndScopeAndGoalDateAndGoalType(
            Long userId, GoalScope scope, LocalDate goalDate, StudyActivityType goalType);

    boolean existsByUserIdAndScopeAndWeekdayAndGoalType(
            Long userId, GoalScope scope, Integer weekday, StudyActivityType goalType);
}
