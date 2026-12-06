package com.doan.studyy.features.flashcard.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.features.study.ui.StudySessionTracker;
import com.doan.studyy.databinding.S03FlashcardCardBaseFragmentBinding;
import com.doan.studyy.features.flashcard.data.FlashcardImageLoader;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardCardViewModel;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardViewModel;

/**
 * Màn hình "Học thẻ" (module 3).
 */
public final class FlashcardCardFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    /** Tùy chọn: mảng id thẻ, chỉ học các thẻ này (dùng cho "ôn lại thẻ"). */
    public static final String ARG_ONLY_CARD_IDS = "flashcard_only_card_ids";
    /** Tùy chọn: true khi học lại các thẻ được đánh dấu isReview trong RoomDB. */
    public static final String ARG_REVIEW_ONLY = "flashcard_review_only";
    private static final long FLIP_HALF_MILLIS = 150L;

    private S03FlashcardCardBaseFragmentBinding binding;
    private FlashcardCardViewModel viewModel;

    private long setId;
    @Nullable
    private long[] onlyIds;
    private boolean reviewOnly;
    private boolean flipping;
    private boolean navigatedToResults;

    private final StudySessionTracker sessionTracker =
            new StudySessionTracker(com.doan.studyy.data.model.StudyActivityType.FLASHCARD);

    public FlashcardCardFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S03FlashcardCardBaseFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new FlashcardViewModel.Factory(requireActivity().getApplication())
        ).get(FlashcardCardViewModel.class);

        Bundle args = getArguments();
        setId = args == null ? 0L : args.getLong(FlashcardBaseFragment.ARG_SET_ID, 0L);
        onlyIds = args == null ? null : args.getLongArray(ARG_ONLY_CARD_IDS);
        reviewOnly = args != null && args.getBoolean(ARG_REVIEW_ONLY, false);

        if (setId == 0L) {
            Toast.makeText(requireContext(), "Chưa chọn bộ thẻ", Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }

        // ================= Gọi các hàm setup ban đầu =================
        flipping = false;
        navigatedToResults = false;
        showSide(false);
        displayCardData();
        setupCardGesturesAndActions();
        setupBackNavigation();

        viewModel.initSession(setId, onlyIds, reviewOnly);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null && !viewModel.isDeckEmpty() && !viewModel.isFinishing()) {
            viewModel.resumeTimerIfNeeded();
            sessionTracker.start();
        }
    }

    @Override
    public void onPause() {
        if (viewModel != null) {
            viewModel.pauseTimerAndSaveProgress();
        }
        sessionTracker.stop();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Lắng nghe thẻ hiện tại, tiến độ, lỗi và sự kiện hoàn thành lượt học
    private void displayCardData() {
        viewModel.getProgressText().observe(getViewLifecycleOwner(), text -> {
            if (binding != null && text != null) {
                binding.tvFlashcardProgressBadge.setText(text);
            }
        });

        viewModel.getCurrentCard().observe(getViewLifecycleOwner(), card -> {
            if (binding == null || card == null) {
                return;
            }
            if (isResumed()) {
                sessionTracker.start();
            }
            showCard(card);
        });

        //hàm kiểm tra sẽ được xóa, Lý do: khi khởi tạo bộ thẻ sẽ bắt buộc không tồn tại
        //bất kỳ bộ thẻ nào không có thẻ
        viewModel.getEmptyDeck().observe(getViewLifecycleOwner(), empty -> {
            if (Boolean.TRUE.equals(empty) && isAdded()) {
                Toast.makeText(requireContext(), "Bộ thẻ chưa có thẻ nào", Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).popBackStack();
            }
        });

        viewModel.getFinishedEvent().observe(getViewLifecycleOwner(), finished -> {
            if (Boolean.TRUE.equals(finished) && !navigatedToResults) {
                navigatedToResults = true;
                navigateToResults();
            }
        });

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }

    /**
     * bản hiện tại chỉ có thể chứa flashcard tiếng Anh
     * term và definition chỉ phù hợp cho thẻ tiếng Anh
     * bản hiện tại chỉ tạm thời, có thể sửa dổi sau này
     */
    private void showCard(@NonNull StudyYDb.FlashcardItem card) {
        binding.layoutCardFront.tvFlashcardTermText.setText(card.term != null ? card.term : "");
        binding.layoutCardBack.tvFlashcardTermText.setText(card.term != null ? card.term : "");
        binding.layoutCardBack.tvFlashcardDefinitionText.setText(
                card.definition != null ? card.definition : ""
        );
        showImage(
                binding.layoutCardFront.ivFlashcardIllustration,
                card.cardId,
                "front",
                card.frontImage
        );
        showImage(
                binding.layoutCardBack.ivFlashcardImage,
                card.cardId,
                "back",
                card.backImage
        );
        showSide(false);
    }

    /** Hiện ảnh của một mặt thẻ từ đường dẫn cục bộ hoặc server; không có ảnh thì ẩn khung ảnh. */
    private void showImage(
            @NonNull ImageView target,
            long cardId,
            @NonNull String side,
            @Nullable String localPath
    ) {
        target.setImageDrawable(null);
        target.setTag(cardId + "/" + side);

        if (localPath == null || localPath.isEmpty()) {
            target.setVisibility(View.GONE);
            return;
        }

        target.setVisibility(View.VISIBLE);
        FlashcardImageLoader.load(
                requireContext(),
                cardId,
                side,
                localPath,
                true,
                bitmap -> {
                    if (binding == null || !(cardId + "/" + side).equals(target.getTag())) {
                        return;
                    }
                    if (bitmap == null) {
                        target.setVisibility(View.GONE);
                    } else {
                        target.setImageBitmap(bitmap);
                    }
                }
        );
    }

    private void showSide(boolean back) {
        binding.layoutCardFront.getRoot().setVisibility(back ? View.GONE : View.VISIBLE);
        binding.layoutCardBack.getRoot().setVisibility(back ? View.VISIBLE : View.GONE);
        binding.layoutCardFront.clFlashcardCardContainer.setRotationY(0f);
        binding.layoutCardBack.clFlashcardCardContainer.setRotationY(0f);
    }


    // ==================== TƯƠNG TÁC NGƯỜI DÙNG (USER INTERACTION) ====================

    private void setupCardGesturesAndActions() {
        float cameraDistance = 8000f * getResources().getDisplayMetrics().density;
        binding.layoutCardFront.clFlashcardCardContainer.setCameraDistance(cameraDistance);
        binding.layoutCardBack.clFlashcardCardContainer.setCameraDistance(cameraDistance);
        bindCardGestures(binding.layoutCardFront.clFlashcardCardContainer, true);
        bindCardGestures(binding.layoutCardBack.clFlashcardCardContainer, false);

        binding.layoutCardFront.btnFlashcardFlip.setOnClickListener(v -> flipTo(true));
        binding.layoutCardFront.btnFlashcardNext.setOnClickListener(v -> handleAdvanceOrFinish());
        binding.layoutCardBack.btnFlashcardRateAgain.setOnClickListener(v -> handleRate(false));
        binding.layoutCardBack.btnFlashcardRateGood.setOnClickListener(v -> handleRate(true));
        binding.btnFlashcardPreviousCard.setOnClickListener(v -> viewModel.previous());
    }

    /** Chạm thẻ = lật; kéo phải = đã thuộc, kéo trái = chưa thuộc (cả hai mặt). */
    private void bindCardGestures(@NonNull View card, boolean frontSide) {
        card.setOnClickListener(v -> flipTo(frontSide));
        card.setOnTouchListener(new CardSwipeListener(
                requireContext(),
                () -> flipping || viewModel.isFinishing(),
                this::handleRate,
                this::showSwipeHint
        ));
    }

    private void showSwipeHint(float progress) {
        if (binding == null) {
            return;
        }
        float slide = 44f * getResources().getDisplayMetrics().density;
        float known = Math.max(0f, progress);
        float again = Math.max(0f, -progress);

        binding.ivFlashcardSwipeKnown.setAlpha(known);
        binding.ivFlashcardSwipeKnown.setTranslationX(-(1f - known) * slide);
        binding.ivFlashcardSwipeKnown.setScaleX(0.7f + 0.3f * known);
        binding.ivFlashcardSwipeKnown.setScaleY(0.7f + 0.3f * known);
        binding.ivFlashcardSwipeReview.setAlpha(again);
        binding.ivFlashcardSwipeReview.setTranslationX((1f - again) * slide);
        binding.ivFlashcardSwipeReview.setScaleX(0.7f + 0.3f * again);
        binding.ivFlashcardSwipeReview.setScaleY(0.7f + 0.3f * again);
    }

    /** Lật thẻ quanh trục dọc. */
    private void flipTo(boolean back) {
        if (binding == null || flipping || viewModel.isDeckEmpty() || viewModel.isFinishing()) {
            return;
        }
        flipping = true;

        View out = back
                ? binding.layoutCardFront.clFlashcardCardContainer
                : binding.layoutCardBack.clFlashcardCardContainer;
        View in = back
                ? binding.layoutCardBack.clFlashcardCardContainer
                : binding.layoutCardFront.clFlashcardCardContainer;

        out.animate().rotationY(90f).setDuration(FLIP_HALF_MILLIS).withEndAction(() -> {
            if (binding == null) {
                flipping = false;
                return;
            }
            showSide(back);
            in.setRotationY(-90f);
            in.animate().rotationY(0f).setDuration(FLIP_HALF_MILLIS)
                    .withEndAction(() -> flipping = false).start();
        }).start();
    }

    private void handleAdvanceOrFinish() {
        if (viewModel.isDeckEmpty() || viewModel.isFinishing()) {
            return;
        }
        viewModel.advance(sessionTracker.lastSessionId());
    }

    private void handleRate(boolean known) {
        if (viewModel.isDeckEmpty() || viewModel.isFinishing()) {
            return;
        }
        viewModel.rate(known, sessionTracker.lastSessionId());
    }


    // ==================== ĐIỀU HƯỚNG & KẾT THÚC (NAVIGATION & FINISH) ====================

    private void setupBackNavigation() {
        binding.btnBack.setOnClickListener(v -> {
            viewModel.pauseTimerAndSaveProgress();
            NavHostFragment.findNavController(this).popBackStack();
        });

        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        viewModel.pauseTimerAndSaveProgress();
                        NavHostFragment.findNavController(FlashcardCardFragment.this).popBackStack();
                    }
                }
        );
    }

    private void navigateToResults() {
        sessionTracker.stop();

        Bundle args = new Bundle();
        args.putLong(FlashcardBaseFragment.ARG_SET_ID, setId);
        args.putLongArray(FlashcardResultsFragment.ARG_MASTERED, viewModel.getMasteredIdsArray());
        args.putLongArray(FlashcardResultsFragment.ARG_REVIEW, viewModel.getReviewIdsArray());
        args.putLong(FlashcardResultsFragment.ARG_SECONDS, viewModel.getElapsedSeconds());

        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.cl_flashcard_card_base_root, true)
                .build();
        NavController controller = NavHostFragment.findNavController(this);
        NavRoutes.navigate(controller, R.id.cl_flashcard_results_root, options, args);
    }
}
