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
import com.doan.studyy.data.model.GroupBlockRemote;
import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.databinding.S05GroupBlocksFragmentBinding;
import com.doan.studyy.databinding.S05GroupMemberBoxItemBinding;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.group.viewmodel.GroupHubViewModel;

import java.util.List;

/** Màn "Danh sách chặn" (chủ nhóm): bấm dấu ba chấm để bỏ chặn. */
public final class GroupBlocksFragment extends BaseScreenFragment {

    private GroupHubViewModel viewModel;
    private S05GroupBlocksFragmentBinding binding;
    private GroupRemote group;

    public GroupBlocksFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        group = GroupState.current();
        if (group == null) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        binding = S05GroupBlocksFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(GroupHubViewModel.class);

        viewModel.blocks.observe(getViewLifecycleOwner(), r -> {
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
                viewModel.loadBlocks(group.getId());
            } else if (r.isError()) {
                viewModel.consume(viewModel.blockResult);
                Toast.makeText(requireContext(), r.getErrorMessage(), Toast.LENGTH_LONG).show();
            }
        });
        viewModel.loadBlocks(group.getId());
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void render(@NonNull List<GroupBlockRemote> blocked) {
        if (binding == null) {
            return;
        }
        // Bỏ dòng mẫu của bản Figma, giữ lại dòng thông báo trống.
        for (int i = binding.llGroupBlocksContainer.getChildCount() - 1; i >= 0; i--) {
            if (binding.llGroupBlocksContainer.getChildAt(i) != binding.tvGroupEmptyText) {
                binding.llGroupBlocksContainer.removeViewAt(i);
            }
        }
        binding.tvGroupEmptyText.setVisibility(blocked.isEmpty() ? View.VISIBLE : View.GONE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (GroupBlockRemote b : blocked) {
            S05GroupMemberBoxItemBinding row = S05GroupMemberBoxItemBinding.inflate(
                    inflater, binding.llGroupBlocksContainer, false);
            row.tvGroupMemberName.setText(b.getUserName());
            row.btnGroupMemberMore.setOnClickListener(v ->
                    new AlertDialog.Builder(requireContext())
                            .setTitle(b.getUserName())
                            .setMessage("Bỏ chặn thành viên này?")
                            .setNegativeButton("Hủy", null)
                            .setPositiveButton("Bỏ chặn", (d, w) ->
                                    viewModel.unblock(group.getId(), b.getUserId()))
                            .show());
            binding.llGroupBlocksContainer.addView(row.getRoot());
        }
    }
}
