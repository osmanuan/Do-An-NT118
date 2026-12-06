package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.databinding.S04TestEditQuestionDialogBinding;
import com.doan.studyy.databinding.S04TestEditQuestionItemBinding;
import com.doan.studyy.databinding.S04TestEditQuestionsFragmentBinding;
import com.doan.studyy.features.test.data.TestEditQuestionsRepository;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.viewmodel.TestEditQuestionsViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

import java.util.ArrayList;
import java.util.List;

/** Màn "Sửa câu hỏi": danh sách câu hỏi của đề, có ô tìm kiếm, sửa và xóa từng câu. */
public final class TestEditQuestionsFragment extends BaseScreenFragment {

    private static final long SEARCH_DELAY_MILLIS = 250L;

    private S04TestEditQuestionsFragmentBinding binding;
    private TestEditQuestionsViewModel viewModel;
    private QuestionAdapter adapter;
    private long testId;
    private boolean draft;

    private final Runnable searchTask = () -> {
        if (binding != null && viewModel != null) {
            viewModel.setQuery(binding.etTestQuestionSearch.getText().toString());
        }
    };

    public TestEditQuestionsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestEditQuestionsFragmentBinding.bind(view);

        Bundle args = getArguments();
        testId = args != null ? args.getLong(TestNavArgs.ARG_TEST_ID, 0L) : 0L;

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestEditQuestionsViewModel.class);

        adapter = new QuestionAdapter();
        binding.rvTestEditQuestions.setAdapter(adapter);

        setupSearch();
        observe();
        viewModel.load(testId);
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.etTestQuestionSearch.removeCallbacks(searchTask);
        }
        super.onDestroyView();
        adapter = null;
        binding = null;
    }

    private void setupSearch() {
        binding.etTestQuestionSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (binding == null) {
                    return;
                }
                binding.etTestQuestionSearch.removeCallbacks(searchTask);
                binding.etTestQuestionSearch.postDelayed(searchTask, SEARCH_DELAY_MILLIS);
            }
        });
    }

    private void observe() {
        viewModel.getVisible().observe(getViewLifecycleOwner(), list -> {
            if (binding == null || adapter == null) {
                return;
            }
            adapter.submitList(list != null ? new ArrayList<>(list) : new ArrayList<>());
            boolean empty = list == null || list.isEmpty();
            binding.tvTestEditQuestionsEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        });
        viewModel.getTotalCount().observe(getViewLifecycleOwner(), n -> {
            if (binding != null) {
                binding.tvTestQuestionCount.setText((n != null ? n : 0) + " câu hỏi");
            }
        });
        viewModel.getDraft().observe(getViewLifecycleOwner(), d -> {
            draft = Boolean.TRUE.equals(d);
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
        });
        viewModel.getMessage().observe(getViewLifecycleOwner(), m -> {
            if (m != null && !m.isEmpty()) {
                viewModel.clearMessage();
                Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void confirmDelete(@NonNull OwnerQuestionRemote q) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Xóa câu hỏi?")
                .setMessage("Câu hỏi này sẽ bị xóa khỏi đề. Bạn chắc chắn?")
                .setPositiveButton("Xóa", (d, w) -> viewModel.delete(q.getId()))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showEditDialog(@NonNull OwnerQuestionRemote q) {
        S04TestEditQuestionDialogBinding d = S04TestEditQuestionDialogBinding.inflate(getLayoutInflater());
        List<OwnerQuestionRemote.Option> options = TestEditQuestionsRepository.sortedOptions(q);

        EditText[] edits = {d.etDialogOption1, d.etDialogOption2, d.etDialogOption3, d.etDialogOption4};
        RadioButton[] radios = {d.rbDialogOption1, d.rbDialogOption2, d.rbDialogOption3, d.rbDialogOption4};
        View[] rows = {null, null, d.llDialogOption3, d.llDialogOption4};

        d.etDialogQuestion.setText(q.getContent());
        int correct = TestEditQuestionsRepository.correctIndexOf(options);
        for (int i = 0; i < edits.length; i++) {
            boolean exists = i < options.size();
            if (rows[i] != null) {
                rows[i].setVisibility(exists ? View.VISIBLE : View.GONE);
            }
            if (exists) {
                edits[i].setText(options.get(i).getContent());
            }
            radios[i].setChecked(i == correct);
            final int index = i;
            // 4 RadioButton rời nhau nên tự giữ chọn một.
            radios[i].setOnCheckedChangeListener((button, checked) -> {
                if (!checked) {
                    return;
                }
                for (int k = 0; k < radios.length; k++) {
                    if (k != index) {
                        radios[k].setChecked(false);
                    }
                }
            });
        }

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Sửa câu hỏi")
                .setView(d.getRoot())
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null)
                .create();
        dialog.setOnShowListener(x -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String content = d.etDialogQuestion.getText().toString().trim();
            if (TextUtils.isEmpty(content)) {
                Toast.makeText(requireContext(), "Nội dung câu hỏi không được để trống", Toast.LENGTH_SHORT).show();
                return;
            }
            List<String> texts = new ArrayList<>();
            for (int i = 0; i < options.size() && i < edits.length; i++) {
                String t = edits[i].getText().toString().trim();
                if (t.isEmpty()) {
                    Toast.makeText(requireContext(), "Đáp án không được để trống", Toast.LENGTH_SHORT).show();
                    return;
                }
                texts.add(t);
            }
            int newCorrect = -1;
            for (int i = 0; i < options.size() && i < radios.length; i++) {
                if (radios[i].isChecked()) {
                    newCorrect = i;
                }
            }
            if (newCorrect < 0) {
                Toast.makeText(requireContext(), "Hãy chọn đáp án đúng", Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.save(q, content, texts, newCorrect);
            dialog.dismiss();
        }));
        dialog.show();
    }

    // ==================== ADAPTER ====================

    private final class QuestionAdapter
            extends ListAdapter<OwnerQuestionRemote, QuestionAdapter.Holder> {

        QuestionAdapter() {
            super(new DiffUtil.ItemCallback<OwnerQuestionRemote>() {
                @Override
                public boolean areItemsTheSame(@NonNull OwnerQuestionRemote a, @NonNull OwnerQuestionRemote b) {
                    return a.getId() == b.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull OwnerQuestionRemote a, @NonNull OwnerQuestionRemote b) {
                    return a == b;
                }
            });
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(S04TestEditQuestionItemBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            OwnerQuestionRemote q = getItem(position);
            holder.bind(q, q.getQuestionOrder() > 0 ? q.getQuestionOrder() : position + 1);
        }

        final class Holder extends RecyclerView.ViewHolder {
            private final S04TestEditQuestionItemBinding b;

            Holder(@NonNull S04TestEditQuestionItemBinding binding) {
                super(binding.getRoot());
                this.b = binding;
            }

            void bind(@NonNull OwnerQuestionRemote q, int number) {
                b.tvQuestionItemTitle.setText("Câu " + number + ": " + q.getContent());
                StringBuilder sb = new StringBuilder();
                List<OwnerQuestionRemote.Option> options = TestEditQuestionsRepository.sortedOptions(q);
                for (int i = 0; i < options.size(); i++) {
                    if (i > 0) {
                        sb.append('\n');
                    }
                    sb.append((char) ('A' + i)).append(". ").append(options.get(i).getContent());
                    if (options.get(i).isCorrect()) {
                        sb.append("  ✓");
                    }
                }
                b.tvQuestionItemOptions.setText(sb);
                b.btnQuestionItemEdit.setOnClickListener(v -> showEditDialog(q));
                // Server chỉ cho xóa câu hỏi khi đề còn là bản nháp.
                b.btnQuestionItemDelete.setVisibility(draft ? View.VISIBLE : View.GONE);
                b.btnQuestionItemDelete.setOnClickListener(v -> confirmDelete(q));
            }
        }
    }
}
