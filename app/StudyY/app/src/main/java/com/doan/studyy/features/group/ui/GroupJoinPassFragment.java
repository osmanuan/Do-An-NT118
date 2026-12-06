package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.databinding.S05GroupJoinPassFragmentBinding;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.group.viewmodel.GroupHubViewModel;

/** Màn "Nhập mật khẩu": server kiểm tra mật khẩu và chỗ trống rồi mới cho vào nhóm. */
public final class GroupJoinPassFragment extends BaseScreenFragment {

    private GroupHubViewModel viewModel;
    private S05GroupJoinPassFragmentBinding binding;

    public GroupJoinPassFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(GroupHubViewModel.class);

        GroupRemote group = GroupState.current();
        if (group == null) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        binding = S05GroupJoinPassFragmentBinding.bind(view);
        binding.tvGroupRoomName.setText(group.getName());
        binding.tvGroupMemberStatus
                .setText(group.getMemberCount() + "/" + group.getMaxMembers() + " thành viên");

        viewModel.saved.observe(getViewLifecycleOwner(), r -> {
            if (r == null) {
                return;
            }
            binding.btnGroupJoinConfirm.setEnabled(!r.isLoading());
            if (r.isSuccess() && r.getData() != null) {
                GroupState.set(r.getData());
                viewModel.consume(viewModel.saved);
                NavOptions options = new NavOptions.Builder()
                        .setPopUpTo(R.id.cl_group_join_pass_root, true)
                        .build();
                NavRoutes.navigate(NavHostFragment.findNavController(this),
                        R.id.cl_group_details_root, options);
            } else if (r.isError()) {
                viewModel.consume(viewModel.saved);
                Toast.makeText(requireContext(), r.getErrorMessage(), Toast.LENGTH_LONG).show();
            }
        });

        binding.btnGroupJoinConfirm.setOnClickListener(v -> {
            if (group.isFull()) {
                Toast.makeText(requireContext(), "Nhóm đã đầy", Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.join(group.getId(), binding.etGroupPassword.getText().toString());
        });
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
