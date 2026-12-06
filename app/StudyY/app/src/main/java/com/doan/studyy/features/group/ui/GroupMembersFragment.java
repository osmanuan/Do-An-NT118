package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.data.model.GroupMemberRemote;
import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.databinding.S05GroupMemberBoxItemBinding;
import com.doan.studyy.databinding.S05GroupMembersFragmentBinding;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.group.viewmodel.GroupHubViewModel;

import java.util.List;

/** Màn "Thành viên": chủ nhóm có thể chặn thành viên khác. */
public final class GroupMembersFragment extends BaseScreenFragment {

    private GroupHubViewModel viewModel;
    private S05GroupMembersFragmentBinding binding;
    private GroupRemote group;

    public GroupMembersFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        group = GroupState.current();
        if (group == null) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        binding = S05GroupMembersFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(GroupHubViewModel.class);

        viewModel.members.observe(getViewLifecycleOwner(), r -> {
            if (r == null) {
                return;
            }
            if (r.isSuccess() && r.getData() != null) {
                render(r.getData());
            } else if (r.isError()) {
                Toast.makeText(requireContext(), r.getErrorMessage(), Toast.LENGTH_LONG).show();
            }
        });
        viewModel.blockResult.observe(getViewLifecycleOwner(), r -> {
            if (r == null) {
                return;
            }
            if (r.isSuccess()) {
                viewModel.consume(viewModel.blockResult);
                viewModel.loadMembers(group.getId());
            } else if (r.isError()) {
                viewModel.consume(viewModel.blockResult);
                Toast.makeText(requireContext(), r.getErrorMessage(), Toast.LENGTH_LONG).show();
            }
        });
        viewModel.loadMembers(group.getId());
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void render(@NonNull List<GroupMemberRemote> members) {
        if (binding == null) {
            return;
        }
        binding.tvGroupMemberCount.setText(members.size() + " thành viên hiện tại");
        binding.llGroupMembersList.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (GroupMemberRemote m : members) {
            S05GroupMemberBoxItemBinding row =
                    S05GroupMemberBoxItemBinding.inflate(inflater, binding.llGroupMembersList, false);
            String label = m.getDisplayName();
            if (m.isOwner()) {
                label += " (Nhóm trưởng)";
            }
            if (m.isMe()) {
                label += " · Bạn";
            }
            row.tvGroupMemberName.setText(label);

            // Chỉ chủ nhóm được chặn, và không chặn chính mình hay chủ nhóm.
            if (!group.isOwner() || m.isMe() || m.isOwner()) {
                row.btnGroupMemberMore.setVisibility(View.GONE);
            } else {
                row.btnGroupMemberMore.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                        .setTitle(m.getDisplayName())
                        .setMessage("Chặn thành viên này khỏi nhóm? Họ sẽ không vào lại được.")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Chặn", (d, w) ->
                                viewModel.block(group.getId(), m.getUserId()))
                        .show());
            }
            binding.llGroupMembersList.addView(row.getRoot());
        }
    }
}
