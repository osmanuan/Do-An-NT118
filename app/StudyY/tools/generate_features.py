import os

BASE_DIR = r"d:\t_anh\do_an\Do-An-NT118\app\StudyY\app\src\main\java\com\doan\studyy\features"

FEATURES = {
    "flashcard": {
        "base_name": "Flashcard",
        "screens": [
            ("Lib", "s03_flashcard_lib_fragment", "S03FlashcardLibFragmentBinding"),
            ("Create", "s03_flashcard_create_fragment", "S03FlashcardCreateFragmentBinding"),
            ("Import", "s03_flashcard_import_fragment", "S03FlashcardImportFragmentBinding"),
            ("Front", "s03_flashcard_front_fragment", "S03FlashcardFrontFragmentBinding"),
            ("Back", "s03_flashcard_back_fragment", "S03FlashcardBackFragmentBinding"),
        ]
    },
    "test": {
        "base_name": "Test",
        "screens": [
            ("Explore", "s04_test_explore_fragment", "S04TestExploreFragmentBinding"),
            ("MyTests", "s04_test_my_tests_fragment", "S04TestMyTestsFragmentBinding"),
            ("Completed", "s04_test_completed_fragment", "S04TestCompletedFragmentBinding"),
            ("Details", "s04_test_details_fragment", "S04TestDetailsFragmentBinding"),
            ("Settings", "s04_test_settings_fragment", "S04TestSettingsFragmentBinding"),
            ("EditSettings", "s04_test_edit_settings_fragment", "S04TestEditSettingsFragmentBinding"),
            ("EnterQuestions", "s04_test_enter_questions_fragment", "S04TestEnterQuestionsFragmentBinding"),
            ("EnterManual", "s04_test_enter_manual_fragment", "S04TestEnterManualFragmentBinding"),
            ("QuestionList", "s04_test_question_list_fragment", "S04TestQuestionListFragmentBinding"),
            ("Taking", "s04_test_taking_fragment", "S04TestTakingFragmentBinding"),
            ("Results", "s04_test_results_fragment", "S04TestResultsFragmentBinding"),
            ("ReviewWrong", "s04_test_review_wrong_fragment", "S04TestReviewWrongFragmentBinding"),
            ("Bookmarked", "s04_test_bookmarked_fragment", "S04TestBookmarkedFragmentBinding"),
            ("ExitDialog", "s04_test_exit_dialog", "S04TestExitDialogBinding"),
        ]
    },
    "group": {
        "base_name": "Group",
        "screens": [
            ("Rooms", "s05_group_rooms_fragment", "S05GroupRoomsFragmentBinding"),
            ("Blocks", "s05_group_blocks_fragment", "S05GroupBlocksFragmentBinding"),
            ("Create", "s05_group_create_fragment", "S05GroupCreateFragmentBinding"),
            ("Details", "s05_group_details_fragment", "S05GroupDetailsFragmentBinding"),
            ("JoinPass", "s05_group_join_pass_fragment", "S05GroupJoinPassFragmentBinding"),
            ("Members", "s05_group_members_fragment", "S05GroupMembersFragmentBinding"),
        ]
    },
    "calendar": {
        "base_name": "Calendar",
        "screens": [
            ("Events", "s06_calendar_events_fragment", "S06CalendarEventsFragmentBinding"),
            ("CreateEvent", "s06_calendar_create_event_fragment", "S06CalendarCreateEventFragmentBinding"),
            ("Adjust", "s06_calendar_adjust_fragment", "S06CalendarAdjustFragmentBinding"),
            ("AdjustTime", "s06_calendar_adjust_time_fragment", "S06CalendarAdjustTimeFragmentBinding"),
            ("Recurrence", "s06_calendar_recurrence_fragment", "S06CalendarRecurrenceFragmentBinding"),
        ]
    },
    "mission": {
        "base_name": "Mission",
        "screens": [
            ("GoalsSheet", "s07_mission_goals_sheet", "S07MissionGoalsSheetBinding"),
        ]
    },
    "state": {
        "base_name": "State",
        "screens": [
            ("Members", "s09_state_members_fragment", "S09StateMembersFragmentBinding"),
            ("MemberInfo", "s09_state_member_info_fragment", "S09StateMemberInfoFragmentBinding"),
            ("MemberState", "s09_state_member_state_fragment", "S09StateMemberStateFragmentBinding"),
        ]
    },
    "message": {
        "base_name": "Message",
        "screens": [
            ("Chat", "s11_message_chat_fragment", "S11MessageChatFragmentBinding"),
            ("Reply", "s11_message_reply_fragment", "S11MessageReplyFragmentBinding"),
        ]
    },
    "meeting": {
        "base_name": "Meeting",
        "screens": [
            ("Devices", "s12_meeting_devices_fragment", "S12MeetingDevicesFragmentBinding"),
            ("Room", "s12_meeting_room_fragment", "S12MeetingRoomFragmentBinding"),
        ]
    },
    "notifications": {
        "base_name": "Notifications",
        "screens": [
            ("Center", "s13_notifications_center_fragment", "S13NotificationsCenterFragmentBinding"),
            ("Settings", "s13_notifications_settings_fragment", "S13NotificationsSettingsFragmentBinding"),
        ]
    }
}

def generate():
    for feat, data in FEATURES.items():
        base_name = data["base_name"]
        pkg = f"com.doan.studyy.features.{feat}"
        feat_dir = os.path.join(BASE_DIR, feat)
        
        data_dir = os.path.join(feat_dir, "data")
        vm_dir = os.path.join(feat_dir, "viewmodel")
        ui_dir = os.path.join(feat_dir, "ui")
        
        os.makedirs(data_dir, exist_ok=True)
        os.makedirs(vm_dir, exist_ok=True)
        os.makedirs(ui_dir, exist_ok=True)
        
        # 1. Base Repository
        base_repo_file = os.path.join(data_dir, f"{base_name}Repository.java")
        base_repo_content = f"""package {pkg}.data;

import com.doan.studyy.core.base.BaseRepository;

public class {base_name}Repository extends BaseRepository {{
    public {base_name}Repository() {{
        super();
    }}
}}
"""
        with open(base_repo_file, "w", encoding="utf-8") as f:
            f.write(base_repo_content)
            
        # 2. Base ViewModel
        base_vm_file = os.path.join(vm_dir, f"{base_name}ViewModel.java")
        base_vm_content = f"""package {pkg}.viewmodel;

import com.doan.studyy.core.base.BaseViewModel;

public class {base_name}ViewModel extends BaseViewModel {{
    public {base_name}ViewModel() {{
        super();
    }}
}}
"""
        with open(base_vm_file, "w", encoding="utf-8") as f:
            f.write(base_vm_content)
            
        # 3. Base Fragment
        base_frag_file = os.path.join(ui_dir, f"{base_name}Fragment.java")
        base_frag_content = f"""package {pkg}.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseScreenFragment;

public class {base_name}Fragment extends BaseScreenFragment {{

    public {base_name}Fragment() {{
    }}

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {{
        super.onViewCreated(view, savedInstanceState);
    }}
}}
"""
        with open(base_frag_file, "w", encoding="utf-8") as f:
            f.write(base_frag_content)
            
        # Per-screen files
        for screen_name, layout_name, binding_name in data["screens"]:
            # Repository
            repo_file = os.path.join(data_dir, f"{screen_name}Repository.java")
            repo_content = f"""package {pkg}.data;

public class {screen_name}Repository extends {base_name}Repository {{
    public {screen_name}Repository() {{
        super();
    }}
}}
"""
            with open(repo_file, "w", encoding="utf-8") as f:
                f.write(repo_content)

            # ViewModel
            vm_file = os.path.join(vm_dir, f"{screen_name}ViewModel.java")
            vm_content = f"""package {pkg}.viewmodel;

public class {screen_name}ViewModel extends {base_name}ViewModel {{
    public {screen_name}ViewModel() {{
        super();
    }}
}}
"""
            with open(vm_file, "w", encoding="utf-8") as f:
                f.write(vm_content)

            # Fragment
            frag_file = os.path.join(ui_dir, f"{screen_name}Fragment.java")
            frag_content = f"""package {pkg}.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.databinding.{binding_name};
import {pkg}.viewmodel.{screen_name}ViewModel;

public class {screen_name}Fragment extends {base_name}Fragment {{

    private {binding_name} binding;
    private {screen_name}ViewModel viewModel;

    public {screen_name}Fragment() {{
    }}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {{
        return inflater.inflate(R.layout.{layout_name}, container, false);
    }}

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {{
        super.onViewCreated(view, savedInstanceState);
        binding = {binding_name}.bind(view);
        viewModel = new ViewModelProvider(this).get({screen_name}ViewModel.class);
    }}

    @Override
    public void onDestroyView() {{
        super.onDestroyView();
        binding = null;
    }}
}}
"""
            with open(frag_file, "w", encoding="utf-8") as f:
                f.write(frag_content)

    print("Generation complete!")

if __name__ == "__main__":
    generate()
