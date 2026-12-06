package com.doan.studyy.features.mission.ui;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.utils.DurationFormat;
import com.doan.studyy.core.utils.GoalLabels;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudyGoal;
import com.doan.studyy.databinding.S07GoalItemBinding;
import com.doan.studyy.databinding.S07GoalsSheetBinding;
import com.doan.studyy.features.mission.data.GoalForm;
import com.doan.studyy.features.mission.data.GoalSchedule;
import com.doan.studyy.features.mission.viewmodel.MissionGoalsViewModel;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Ngăn kéo "Mục tiêu": trượt từ dưới lên, nổi trên app.
 *
 * <ul>
 *   <li>Xem mục tiêu của từng ngày (‹ ngày › hoặc chạm vào ngày để chọn).</li>
 *   <li>Chạm vào một mục tiêu không làm gì; nhấn giữ mới hiện menu Tùy chỉnh / Xóa.</li>
 *   <li>Thêm mục tiêu: một ngày, hằng tuần theo các thứ tự chọn (bỏ thứ nào thì thứ đó
 *       không có), hoặc nhiều ngày tùy chọn chọn tay trên lịch.</li>
 * </ul>
 *
 * <p>Là {@link BottomSheetDialogFragment} thuần (không phải destination trong nav graph)
 * nên mở thẳng từ Trang chủ, không đổi màn hình.
 */
public final class GoalsSheetFragment extends BottomSheetDialogFragment {

    public static final String TAG = "goals_sheet";
    /** Khóa FragmentResult báo Trang chủ tải lại mục tiêu khi sheet đóng. */
    public static final String RESULT_KEY = "goals_sheet_closed";

    private S07GoalsSheetBinding binding;
    private MissionGoalsViewModel viewModel;

    /** Mục tiêu đang sửa; null khi thêm mới. */
    @Nullable
    private StudyGoal editing;

    /** Ngày của chế độ "Một ngày". */
    private LocalDate onceDate = LocalDate.now();
    private final Set<Integer> weekdays = new TreeSet<>();
    private final Set<LocalDate> customDates = new TreeSet<>();

    /** Mở ngăn kéo từ {@code host}; kết quả đóng được gửi về child fragment manager của host. */
    public static void show(@NonNull Fragment host) {
        FragmentManager fm = host.getChildFragmentManager();
        if (!fm.isStateSaved() && fm.findFragmentByTag(TAG) == null) {
            new GoalsSheetFragment().show(fm, TAG);
        }
    }

    @Override
    public int getTheme() {
        return R.style.ThemeOverlay_StudyY_Sheet;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = S07GoalsSheetBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(MissionGoalsViewModel.class);

        buildWeekdayChips();

        binding.btnGoalsPrev.setOnClickListener(v -> shiftDay(-1));
        binding.btnGoalsNext.setOnClickListener(v -> shiftDay(1));
        binding.tvGoalsDate.setOnClickListener(v -> pickDate(viewModel.currentDate(), false, d -> {
            clearList();
            viewModel.setDate(d);
        }));

        binding.btnGoalsAdd.setOnClickListener(v -> openForm(null));
        binding.btnGoalCancel.setOnClickListener(v -> closeForm());
        binding.btnGoalSave.setOnClickListener(v -> save());
        binding.rgGoalType.setOnCheckedChangeListener((group, id) -> refreshCountField());
        binding.rgGoalRepeat.setOnCheckedChangeListener((group, id) -> refreshRepeat());

        binding.tvGoalOnceDate.setOnClickListener(v -> pickDate(onceDate, true, d -> {
            onceDate = d;
            refreshRepeat();
        }));
        binding.btnGoalAddDate.setOnClickListener(v -> pickDate(LocalDate.now(), true, d -> {
            customDates.add(d);
            refreshDateChips();
        }));
        binding.chipGoalPresetEvery.setOnClickListener(v -> setWeekdays(GoalSchedule.EVERY_DAY));
        binding.chipGoalPresetWork.setOnClickListener(v -> setWeekdays(GoalSchedule.WORKDAYS));
        binding.chipGoalPresetWeekend.setOnClickListener(v -> setWeekdays(GoalSchedule.WEEKEND));

        viewModel.getDate().observe(getViewLifecycleOwner(), d -> showDate(d));
        viewModel.getGoals().observe(getViewLifecycleOwner(), this::showGoals);
        viewModel.getCreateState().observe(getViewLifecycleOwner(), this::onCreated);
        viewModel.getUpdateState().observe(getViewLifecycleOwner(), this::onUpdated);
        viewModel.getDeleteState().observe(getViewLifecycleOwner(), this::onDeleted);
        viewModel.load();
    }

    @Override
    public void onStart() {
        super.onStart();
        // Mở thẳng ở trạng thái đầy đủ, không có nấc thu nhỏ giữa chừng.
        if (getDialog() instanceof BottomSheetDialog) {
            BottomSheetBehavior<?> behavior = ((BottomSheetDialog) getDialog()).getBehavior();
            behavior.setSkipCollapsed(true);
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        }
    }

    // ------------------------------------------------------------------ ngày xem

    private void shiftDay(int delta) {
        clearList(); // không để mục tiêu của ngày cũ nằm dưới nhãn ngày mới
        viewModel.setDate(viewModel.currentDate().plusDays(delta));
    }

    private void clearList() {
        binding.llGoalsList.removeAllViews();
        binding.tvGoalsEmpty.setVisibility(View.GONE);
    }

    private void showDate(@Nullable LocalDate day) {
        if (day == null) {
            return;
        }
        binding.tvGoalsDate.setText(dayLabel(day));
    }

    @NonNull
    private static String dayLabel(@NonNull LocalDate day) {
        LocalDate today = LocalDate.now();
        String date = String.format(Locale.ROOT, "%02d/%02d/%d",
                day.getDayOfMonth(), day.getMonthValue(), day.getYear());
        String name;
        if (day.equals(today)) {
            name = "Hôm nay";
        } else if (day.equals(today.plusDays(1))) {
            name = "Ngày mai";
        } else if (day.equals(today.minusDays(1))) {
            name = "Hôm qua";
        } else {
            name = GoalSchedule.weekdayName(day.getDayOfWeek().getValue());
        }
        return name + ", " + date;
    }

    /** Hộp chọn ngày; {@code future} = chỉ cho chọn từ hôm nay tới 1 năm. */
    private void pickDate(@NonNull LocalDate initial, boolean future, @NonNull DayConsumer onPicked) {
        LocalDate today = LocalDate.now();
        LocalDate start = future && initial.isBefore(today) ? today : initial;
        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (picker, y, m, d) -> {
                    if (binding != null) {
                        onPicked.accept(LocalDate.of(y, m + 1, d));
                    }
                },
                start.getYear(), start.getMonthValue() - 1, start.getDayOfMonth());
        if (future) {
            dialog.getDatePicker().setMinDate(toMillis(today));
            dialog.getDatePicker().setMaxDate(toMillis(today.plusDays(GoalSchedule.MAX_DAYS_AHEAD)));
        }
        dialog.show();
    }

    private static long toMillis(@NonNull LocalDate day) {
        return day.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private interface DayConsumer {
        void accept(@NonNull LocalDate day);
    }

    // ---------------------------------------------------------------- danh sách

    private void showGoals(@Nullable Resource<List<StudyGoal>> resource) {
        if (resource == null || resource.isLoading()) {
            return;
        }
        binding.llGoalsList.removeAllViews();
        int shown = 0;
        if (resource.isSuccess() && resource.getData() != null) {
            for (StudyGoal goal : resource.getData()) {
                if (goal.getGoalType() == StudyActivityType.GROUP_STUDY) {
                    continue;
                }
                addRow(goal);
                shown++;
            }
        }
        if (resource.isError()) {
            binding.tvGoalsEmpty.setText(resource.getErrorMessage());
        } else {
            binding.tvGoalsEmpty.setText(R.string.goals_sheet_empty);
        }
        binding.tvGoalsEmpty.setVisibility(shown == 0 ? View.VISIBLE : View.GONE);
    }

    private void addRow(@NonNull StudyGoal goal) {
        S07GoalItemBinding row = S07GoalItemBinding.inflate(
                getLayoutInflater(), binding.llGoalsList, false);
        boolean weekly = StudyGoal.SCOPE_WEEKLY.equalsIgnoreCase(goal.getScope());
        Integer weekday = goal.getWeekday();
        String repeat = weekly && weekday != null && weekday >= 1 && weekday <= 7
                ? " · hằng tuần " + GoalSchedule.weekdayShort(weekday)
                : "";
        row.tvGoalItemTitle.setText(GoalLabels.typeName(goal.getGoalType()) + repeat);
        row.tvGoalItemDetail.setText(detailOf(goal));
        row.pbGoalItem.setProgress(goal.getProgressPercent());
        // Chạm thường: không làm gì. Chỉ nhấn giữ mới có menu.
        row.getRoot().setOnLongClickListener(v -> {
            showMenu(v, goal);
            return true;
        });
        binding.llGoalsList.addView(row.getRoot());
    }

    @NonNull
    private static String detailOf(@NonNull StudyGoal goal) {
        StringBuilder sb = new StringBuilder();
        if (goal.getTargetSeconds() > 0L) {
            sb.append(DurationFormat.shortDuration(goal.getProgressSeconds()))
                    .append(" / ")
                    .append(DurationFormat.shortDuration(goal.getTargetSeconds()));
        }
        if (goal.getTargetCount() > 0) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(String.format(Locale.ROOT, "mục tiêu %d %s", goal.getTargetCount(),
                    goal.getGoalType() == StudyActivityType.TEST ? "câu" : "thẻ"));
        }
        sb.append(String.format(Locale.ROOT, " (%d%%)", goal.getProgressPercent()));
        return sb.toString();
    }

    private void showMenu(@NonNull View anchor, @NonNull StudyGoal goal) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenu().add(Menu.NONE, 1, 1, R.string.goals_menu_edit);
        menu.getMenu().add(Menu.NONE, 2, 2, R.string.goals_menu_delete);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                openForm(goal);
            } else {
                confirmDelete(goal);
            }
            return true;
        });
        menu.show();
    }

    private void confirmDelete(@NonNull StudyGoal goal) {
        boolean weekly = StudyGoal.SCOPE_WEEKLY.equalsIgnoreCase(goal.getScope());
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.goal_delete_title)
                .setMessage(weekly ? R.string.goals_delete_weekly_message : R.string.goal_delete_message)
                .setNegativeButton(R.string.goals_form_cancel, null)
                .setPositiveButton(R.string.goal_action_delete, (d, w) -> viewModel.delete(goal.getId()))
                .show();
    }

    private void onDeleted(@Nullable Resource<Void> resource) {
        if (resource == null || resource.isLoading()) {
            return;
        }
        viewModel.consumeDelete();
        if (resource.isSuccess()) {
            viewModel.load();
        } else {
            Toast.makeText(requireContext(), resource.getErrorMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // --------------------------------------------------------------------- form

    /** @param goal null = thêm mới; khác null = sửa (loại và lịch lặp giữ nguyên). */
    private void openForm(@Nullable StudyGoal goal) {
        editing = goal;
        boolean edit = goal != null;
        binding.tvGoalFormTitle.setText(edit ? R.string.goals_form_title_edit : R.string.goals_form_title_add);
        binding.llGoalRepeat.setVisibility(edit ? View.GONE : View.VISIBLE);
        for (int i = 0; i < binding.rgGoalType.getChildCount(); i++) {
            binding.rgGoalType.getChildAt(i).setEnabled(!edit);
        }
        binding.tvGoalError.setVisibility(View.GONE);

        if (edit) {
            binding.rgGoalType.check(radioOf(goal.getGoalType()));
            long minutes = (goal.getTargetSeconds() + 59L) / 60L; // làm tròn lên, không mất mục tiêu < 1 phút
            binding.etGoalMinutes.setText(minutes > 0 ? String.valueOf(minutes) : "");
            binding.etGoalCount.setText(goal.getTargetCount() > 0 ? String.valueOf(goal.getTargetCount()) : "");
        } else {
            LocalDate viewed = viewModel.currentDate();
            onceDate = viewed.isBefore(LocalDate.now()) ? LocalDate.now() : viewed;
            customDates.clear();
            weekdays.clear();
            weekdays.add(onceDate.getDayOfWeek().getValue());
            binding.rgGoalType.check(R.id.rb_goal_type_self);
            binding.rgGoalRepeat.check(R.id.rb_goal_repeat_once);
            binding.etGoalMinutes.setText("");
            binding.etGoalCount.setText("");
            refreshWeekdayChips();
            refreshDateChips();
            refreshRepeat();
        }
        refreshCountField();
        binding.llGoalForm.setVisibility(View.VISIBLE);
        binding.btnGoalsAdd.setVisibility(View.GONE);
        binding.etGoalMinutes.requestFocus();
        final ScrollView sv = binding.svGoalsSheet;
        sv.post(() -> sv.fullScroll(View.FOCUS_DOWN));
    }

    private void closeForm() {
        editing = null;
        binding.llGoalForm.setVisibility(View.GONE);
        binding.btnGoalsAdd.setVisibility(View.VISIBLE);
    }

    private static int radioOf(@NonNull StudyActivityType type) {
        switch (type) {
            case FLASHCARD:
                return R.id.rb_goal_type_flashcard;
            case TEST:
                return R.id.rb_goal_type_test;
            default:
                return R.id.rb_goal_type_self;
        }
    }

    @NonNull
    private StudyActivityType selectedType() {
        int id = binding.rgGoalType.getCheckedRadioButtonId();
        if (id == R.id.rb_goal_type_flashcard) {
            return StudyActivityType.FLASHCARD;
        }
        if (id == R.id.rb_goal_type_test) {
            return StudyActivityType.TEST;
        }
        return StudyActivityType.OUTSIDE_STUDY;
    }

    private void refreshCountField() {
        StudyActivityType type = selectedType();
        boolean count = GoalForm.usesCount(type);
        binding.llGoalCount.setVisibility(count ? View.VISIBLE : View.GONE);
        binding.tvGoalCountUnit.setText(
                type == StudyActivityType.TEST ? R.string.goals_unit_questions : R.string.goals_unit_cards);
    }

    // ------------------------------------------------------------------ lặp lại

    @NonNull
    private GoalSchedule.Mode selectedMode() {
        int id = binding.rgGoalRepeat.getCheckedRadioButtonId();
        if (id == R.id.rb_goal_repeat_weekdays) {
            return GoalSchedule.Mode.WEEKDAYS;
        }
        if (id == R.id.rb_goal_repeat_dates) {
            return GoalSchedule.Mode.DATES;
        }
        return GoalSchedule.Mode.ONCE;
    }

    private void refreshRepeat() {
        GoalSchedule.Mode mode = selectedMode();
        binding.tvGoalOnceDate.setText(dayLabel(onceDate));
        binding.tvGoalOnceDate.setVisibility(mode == GoalSchedule.Mode.ONCE ? View.VISIBLE : View.GONE);
        binding.llGoalWeekdays.setVisibility(mode == GoalSchedule.Mode.WEEKDAYS ? View.VISIBLE : View.GONE);
        binding.llGoalDates.setVisibility(mode == GoalSchedule.Mode.DATES ? View.VISIBLE : View.GONE);
    }

    /** Bảy chip T2..CN; chạm để chọn / bỏ chọn từng thứ. */
    private void buildWeekdayChips() {
        binding.cgGoalWeekdays.removeAllViews();
        for (int day = 1; day <= 7; day++) {
            final int weekday = day;
            Chip chip = new Chip(requireContext());
            chip.setText(GoalSchedule.weekdayShort(day));
            chip.setCheckable(true);
            chip.setCheckedIconVisible(true);
            chip.setChecked(weekdays.contains(day));
            chip.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    weekdays.add(weekday);
                } else {
                    weekdays.remove(weekday);
                }
            });
            binding.cgGoalWeekdays.addView(chip);
        }
    }

    private void setWeekdays(@NonNull Set<Integer> days) {
        weekdays.clear();
        weekdays.addAll(days);
        refreshWeekdayChips();
    }

    private void refreshWeekdayChips() {
        for (int i = 0; i < binding.cgGoalWeekdays.getChildCount(); i++) {
            Chip chip = (Chip) binding.cgGoalWeekdays.getChildAt(i);
            chip.setChecked(weekdays.contains(i + 1));
        }
    }

    private void refreshDateChips() {
        binding.cgGoalDates.removeAllViews();
        for (LocalDate day : new TreeSet<>(customDates)) {
            Chip chip = new Chip(requireContext());
            chip.setText(String.format(Locale.ROOT, "%s %02d/%02d",
                    GoalSchedule.weekdayShort(day.getDayOfWeek().getValue()),
                    day.getDayOfMonth(), day.getMonthValue()));
            chip.setCloseIconVisible(true);
            chip.setOnCloseIconClickListener(v -> {
                customDates.remove(day);
                refreshDateChips();
            });
            binding.cgGoalDates.addView(chip);
        }
    }

    // --------------------------------------------------------------------- lưu

    private void save() {
        StudyActivityType type = editing != null ? editing.getGoalType() : selectedType();
        GoalForm.Result result = GoalForm.validate(
                type,
                binding.etGoalMinutes.getText().toString(),
                binding.etGoalCount.getText().toString());
        if (!result.isOk()) {
            showFormError(result.getError());
            return;
        }
        if (editing != null) {
            binding.tvGoalError.setVisibility(View.GONE);
            viewModel.update(editing, result.getTargetSeconds(), result.getTargetCount());
            return;
        }
        GoalSchedule.Plan plan = GoalSchedule.plan(
                selectedMode(), onceDate, new HashSet<>(weekdays), new TreeSet<>(customDates),
                LocalDate.now());
        if (!plan.isOk()) {
            showFormError(plan.getError());
            return;
        }
        binding.tvGoalError.setVisibility(View.GONE);
        viewModel.create(type, result.getTargetSeconds(), result.getTargetCount(), plan.getSlots());
    }

    private void onCreated(@Nullable Resource<GoalSchedule.BatchResult> resource) {
        if (resource == null) {
            return;
        }
        binding.btnGoalSave.setEnabled(!resource.isLoading());
        if (resource.isLoading() || resource.getData() == null) {
            return;
        }
        viewModel.consumeCreate();
        GoalSchedule.BatchResult batch = resource.getData();
        if (batch.getCreated() > 0) {
            viewModel.load();
        }
        if (batch.isSuccess() && batch.getCreated() > 0) {
            closeForm();
            Toast.makeText(requireContext(), batch.summary(), Toast.LENGTH_SHORT).show();
        } else {
            // Lỗi hoặc toàn bộ đã có: giữ form để người dùng thử lại (mục đã có sẽ được bỏ qua).
            showFormError(batch.summary());
        }
    }

    private void onUpdated(@Nullable Resource<StudyGoal> resource) {
        if (resource == null) {
            return;
        }
        binding.btnGoalSave.setEnabled(!resource.isLoading());
        if (resource.isLoading()) {
            return;
        }
        viewModel.consumeUpdate();
        if (resource.isSuccess()) {
            closeForm();
            viewModel.load();
        } else {
            showFormError(resource.getErrorMessage());
        }
    }

    private void showFormError(@Nullable String message) {
        binding.tvGoalError.setText(message == null ? "" : message);
        binding.tvGoalError.setVisibility(View.VISIBLE);
    }

    // ---------------------------------------------------------------- vòng đời

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onDismiss(@NonNull android.content.DialogInterface dialog) {
        super.onDismiss(dialog);
        // Báo Trang chủ tải lại mục tiêu (kể cả khi người dùng vừa thêm / sửa / xóa).
        if (isAdded()) {
            getParentFragmentManager().setFragmentResult(RESULT_KEY, new Bundle());
        }
    }
}
