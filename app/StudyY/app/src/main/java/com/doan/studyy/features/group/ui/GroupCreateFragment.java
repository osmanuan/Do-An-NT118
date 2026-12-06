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
import com.doan.studyy.databinding.S05GroupCreateFragmentBinding;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.group.data.MemberLimit;
import com.doan.studyy.features.group.viewmodel.GroupHubViewModel;

/** Màn "Tạo nhóm": kiểm tra form rồi tạo nhóm trên server. */
public final class GroupCreateFragment extends BaseScreenFragment {

    private GroupHubViewModel viewModel;
    private S05GroupCreateFragmentBinding binding;

    public GroupCreateFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05GroupCreateFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(GroupHubViewModel.class);

        binding.etGroupPassword.setVisibility(
                binding.cbGroupPassword.isChecked() ? View.VISIBLE : View.GONE);
        binding.cbGroupPassword.setOnCheckedChangeListener((b, checked) ->
                binding.etGroupPassword.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.btnGroupPasswordContainer.setOnClickListener(v -> binding.cbGroupPassword.toggle());

        viewModel.saved.observe(getViewLifecycleOwner(), r -> {
            if (r == null) {
                return;
            }
            binding.btnGroupCreate.setEnabled(!r.isLoading());
            if (r.isSuccess() && r.getData() != null) {
                GroupRemote g = r.getData();
                viewModel.consume(viewModel.saved);
                GroupState.set(g);
                Toast.makeText(requireContext(), "Đã tạo nhóm", Toast.LENGTH_SHORT).show();
                NavOptions options = new NavOptions.Builder()
                        .setPopUpTo(R.id.cl_group_create_root, true)
                        .build();
                NavRoutes.navigate(NavHostFragment.findNavController(this),
                        R.id.cl_group_details_root, options);
            } else if (r.isError()) {
                viewModel.consume(viewModel.saved);
                Toast.makeText(requireContext(), r.getErrorMessage(), Toast.LENGTH_LONG).show();
            }
        });

        binding.btnGroupCreate.setOnClickListener(v -> submit());
        binding.btnGroupMembersMinus.setOnClickListener(v -> stepMembers(-MemberLimit.STEP));
        binding.btnGroupMembersPlus.setOnClickListener(v -> stepMembers(MemberLimit.STEP));
    }

    /** Tăng/giảm số thành viên theo bước, giữ trong khoảng 2..50. */
    private void stepMembers(int delta) {
        int cur = MemberLimit.parse(binding.etGroupMaxMembers.getText().toString());
        if (cur < 0) {
            cur = MemberLimit.DEFAULT; // nhập sai: bắt đầu từ mặc định
        }
        int next = MemberLimit.step(cur, delta);
        binding.etGroupMaxMembers.setText(String.valueOf(next));
        binding.etGroupMaxMembers.setError(null);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void submit() {
        String n = binding.etGroupName.getText().toString().trim();
        if (n.isEmpty()) {
            binding.etGroupName.setError("Nhập tên nhóm");
            return;
        }
        int limit = MemberLimit.parse(binding.etGroupMaxMembers.getText().toString());
        if (!MemberLimit.isValid(limit)) {
            binding.etGroupMaxMembers.setError("Từ " + MemberLimit.MIN + " đến " + MemberLimit.MAX);
            return;
        }
        String secret = null;
        if (binding.cbGroupPassword.isChecked()) {
            secret = binding.etGroupPassword.getText().toString();
            if (secret.length() < 4) {
                binding.etGroupPassword.setError("Mật khẩu tối thiểu 4 ký tự");
                return;
            }
        }
        viewModel.create(n, binding.etGroupDescription.getText().toString().trim(), limit, secret);
    }
}
