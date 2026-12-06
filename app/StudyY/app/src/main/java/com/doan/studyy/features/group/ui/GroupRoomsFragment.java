package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.databinding.S05GroupRoomsFragmentBinding;
import com.doan.studyy.databinding.S05GroupSetItemBinding;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.group.data.GroupState.Sort;
import com.doan.studyy.features.group.viewmodel.GroupHubViewModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Màn "Danh sách nhóm": hai tab (đã tham gia / khám phá), tìm kiếm, sắp xếp.
 * Dữ liệu lấy từ Group service. Nút "Tham gia bằng mã" nhập mã mời 6 ký tự.
 */
public final class GroupRoomsFragment extends BaseScreenFragment {

    private boolean joinedTab = true;
    private Sort sort = Sort.AZ;
    private S05GroupRoomsFragmentBinding binding;
    private GroupHubViewModel vm;
    private List<GroupRemote> mine = new ArrayList<>();
    private List<GroupRemote> explore = new ArrayList<>();

    public GroupRoomsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05GroupRoomsFragmentBinding.bind(view);
        vm = new ViewModelProvider(this).get(GroupHubViewModel.class);

        binding.btnGroupFilterMyRooms.setOnClickListener(v -> {
            joinedTab = true;
            render();
        });
        binding.btnGroupFilterExplore.setOnClickListener(v -> {
            joinedTab = false;
            render();
        });

        binding.etGroupSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                render();
            }
        });

        View menu = binding.llGroupSortMenu;
        binding.btnGroupSort.setOnClickListener(v ->
                menu.setVisibility(menu.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        bindSort(binding.cbGroupSortAz, Sort.AZ);
        bindSort(binding.cbGroupSortZa, Sort.ZA);
        bindSort(binding.cbGroupSortNewest, Sort.NEWEST);
        bindSort(binding.cbGroupSortOldest, Sort.OLDEST);
        bindSort(binding.cbGroupSortMost, Sort.MOST);
        bindSort(binding.cbGroupSortLeast, Sort.LEAST);

        // Dòng phụ ở đầu màn: bấm để nhập mã mời.
        binding.tvGroupSubtitle.setText("Có mã mời? Chạm vào đây để tham gia");
        binding.tvGroupSubtitle.setClickable(true);
        binding.tvGroupSubtitle.setOnClickListener(v -> askInviteCode());

        vm.mine.observe(getViewLifecycleOwner(), r -> {
            if (r != null && r.isSuccess() && r.getData() != null) {
                mine = r.getData();
                render();
            }
        });
        vm.explore.observe(getViewLifecycleOwner(), r -> {
            if (r != null && r.isSuccess() && r.getData() != null) {
                explore = r.getData();
                render();
            }
        });
        vm.saved.observe(getViewLifecycleOwner(), r -> {
            if (r == null || r.isLoading()) {
                return;
            }
            vm.consume(vm.saved);
            if (r.isSuccess() && r.getData() != null) {
                open(r.getData());
            }
        });
        vm.getError().observe(getViewLifecycleOwner(), e -> {
            if (e != null) {
                Toast.makeText(requireContext(), e.getUserMessage(), Toast.LENGTH_LONG).show();
                vm.clearError();
            }
        });

        render();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Quay lại từ màn chi tiết (vừa rời/tạo nhóm) thì tải lại.
        vm.loadLists();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void askInviteCode() {
        EditText input = new EditText(requireContext());
        input.setHint("Mã mời, ví dụ K7PQ2M");
        input.setSingleLine(true);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(requireContext());
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(requireContext())
                .setTitle("Tham gia bằng mã")
                .setView(box)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Tham gia", (d, w) -> {
                    String code = input.getText().toString().trim();
                    if (code.isEmpty()) {
                        return;
                    }
                    vm.joinByCode(code, null);
                })
                .show();
    }

    private void bindSort(CheckBox box, Sort value) {
        box.setChecked(value == sort);
        box.setOnClickListener(v -> {
            sort = value;
            CheckBox[] boxes = {binding.cbGroupSortAz, binding.cbGroupSortZa,
                    binding.cbGroupSortNewest, binding.cbGroupSortOldest,
                    binding.cbGroupSortMost, binding.cbGroupSortLeast};
            for (CheckBox other : boxes) {
                other.setChecked(other == box);
            }
            binding.llGroupSortMenu.setVisibility(View.GONE);
            render();
        });
    }

    private void render() {
        if (binding == null) {
            return;
        }
        binding.incGroupMyGroups.getRoot().setVisibility(joinedTab ? View.VISIBLE : View.GONE);
        binding.incGroupDiscover.getRoot().setVisibility(joinedTab ? View.GONE : View.VISIBLE);
        styleTabs();

        String query = binding.etGroupSearch.getText().toString();
        // Tab khám phá chỉ hiện nhóm mình chưa vào.
        List<GroupRemote> source = joinedTab ? mine : notJoined(explore);
        List<GroupRemote> groups = GroupState.filter(source, query, sort);

        LinearLayout list = joinedTab
                ? binding.incGroupMyGroups.llGroupList
                : binding.incGroupDiscover.llGroupDiscoverList;
        TextView empty = joinedTab
                ? binding.incGroupMyGroups.tvGroupEmptyList
                : binding.incGroupDiscover.tvGroupDiscoverEmptyList;

        list.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int gap = (int) (5 * getResources().getDisplayMetrics().density);

        for (GroupRemote g : groups) {
            S05GroupSetItemBinding item = S05GroupSetItemBinding.inflate(inflater, list, false);
            item.tvGroupSetTitle.setText(g.getName());
            String lock = g.hasPassword() ? " · Có mật khẩu" : "";
            String full = !g.isJoined() && g.isFull() ? " · Đã đầy" : "";
            item.tvGroupSetSubtitle
                    .setText(g.getMemberCount() + "/" + g.getMaxMembers() + " thành viên" + lock + full);

            LinearLayout.LayoutParams lp =
                    (LinearLayout.LayoutParams) item.getRoot().getLayoutParams();
            lp.bottomMargin = gap;
            item.getRoot().setLayoutParams(lp);

            item.getRoot().setOnClickListener(v -> open(g));
            list.addView(item.getRoot());
        }

        empty.setVisibility(groups.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private static List<GroupRemote> notJoined(List<GroupRemote> all) {
        List<GroupRemote> out = new ArrayList<>();
        for (GroupRemote g : all) {
            if (!g.isJoined()) {
                out.add(g);
            }
        }
        return out;
    }

    private void open(GroupRemote g) {
        GroupState.set(g);
        int dest = !g.isJoined() && g.hasPassword()
                ? R.id.cl_group_join_pass_root
                : R.id.cl_group_details_root;
        NavRoutes.navigate(NavHostFragment.findNavController(this), dest);
    }

    private void styleTabs() {
        TextView[] tabs = {binding.btnGroupFilterMyRooms, binding.btnGroupFilterExplore};
        for (int i = 0; i < tabs.length; i++) {
            boolean on = (i == 0) == joinedTab;
            tabs[i].setBackgroundResource(on
                    ? R.drawable.bg_rectangle_13radius_blue_light
                    : R.drawable.bg_rectangle_13radius_white);
            tabs[i].setTextColor(ContextCompat.getColor(requireContext(),
                    on ? R.color.study_blue : R.color.study_muted));
        }
    }
}
