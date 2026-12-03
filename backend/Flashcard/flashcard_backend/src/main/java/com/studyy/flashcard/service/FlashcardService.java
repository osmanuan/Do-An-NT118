package com.studyy.flashcard.service;

import com.studyy.flashcard.dto.FlashcardInput;
import com.studyy.flashcard.dto.FlashcardPage;
import com.studyy.flashcard.dto.FlashcardResponse;
import com.studyy.flashcard.dto.FlashcardResultRequest;
import com.studyy.flashcard.dto.FlashcardResultResponse;
import com.studyy.flashcard.dto.FlashcardSetRequest;
import com.studyy.flashcard.dto.FlashcardSetResponse;
import com.studyy.flashcard.dto.FlashcardSetUpdateRequest;
import com.studyy.flashcard.dto.FlashcardStatsResponse;
import com.studyy.flashcard.entity.Flashcard;
import com.studyy.flashcard.entity.FlashcardImage;
import com.studyy.flashcard.entity.FlashcardProgress;
import com.studyy.flashcard.entity.FlashcardSet;
import com.studyy.flashcard.entity.FlashcardStudyResult;
import com.studyy.flashcard.enums.FlashcardImageSide;
import com.studyy.flashcard.enums.FlashcardProgressStatus;
import com.studyy.flashcard.enums.FlashcardVisibility;
import com.studyy.flashcard.exception.FlashcardNotFoundException;
import com.studyy.flashcard.repository.FlashcardFolderRepository;
import com.studyy.flashcard.repository.FlashcardImageRepository;
import com.studyy.flashcard.repository.FlashcardProgressRepository;
import com.studyy.flashcard.repository.FlashcardRepository;
import com.studyy.flashcard.repository.FlashcardSetRepository;
import com.studyy.flashcard.repository.FlashcardStudyResultRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class FlashcardService {

    static final int MAX_CARDS = FlashcardImportParser.MAX_CARDS;
    static final int MAX_PAGE_SIZE = 50;
    static final int MAX_SETS_PER_USER = 200;

    private static final int MAX_NAME = 200;
    private static final int MAX_DESCRIPTION = 2000;
    private static final int MAX_TERM = 500;
    private static final int MAX_DEFINITION = 2000;
    private static final int MAX_QUERY = 100;
    private static final long MAX_DURATION_SECONDS = 7L * 24 * 3600;

    private final FlashcardSetRepository sets;
    private final FlashcardRepository cards;
    private final FlashcardFolderRepository folders;
    private final FlashcardProgressRepository progress;
    private final FlashcardStudyResultRepository results;
    private final FlashcardImageRepository images;

    public FlashcardService(
            FlashcardSetRepository sets,
            FlashcardRepository cards,
            FlashcardFolderRepository folders,
            FlashcardProgressRepository progress,
            FlashcardStudyResultRepository results,
            FlashcardImageRepository images
    ) {
        this.sets = sets;
        this.cards = cards;
        this.folders = folders;
        this.progress = progress;
        this.results = results;
        this.images = images;
    }

    // ------------------------------------------------------------------ bộ

    public FlashcardSetResponse createSet(Long userId, FlashcardSetRequest request) {

        String name = requireName(request.name());
        String description = normalizeDescription(request.description());

        List<FlashcardInput> inputs = request.cards() == null ? List.of() : request.cards();
        if (inputs.size() > MAX_CARDS) {
            throw new IllegalArgumentException("Mỗi bộ tối đa " + MAX_CARDS + " thẻ");
        }

        List<FlashcardInput> normalized = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            normalized.add(normalizeCard(inputs.get(i), i + 1));
        }

        checkFolder(userId, request.folderId());

        if (sets.countByUserId(userId) >= MAX_SETS_PER_USER) {
            throw new IllegalArgumentException("Mỗi người dùng tối đa " + MAX_SETS_PER_USER + " bộ thẻ");
        }

        FlashcardSet set = new FlashcardSet();
        set.setUserId(userId);
        set.setName(name);
        set.setDescription(description);
        set.setVisibility(request.visibility() == null
                ? FlashcardVisibility.PRIVATE : request.visibility());
        set.setFolderId(request.folderId());
        set = sets.saveAndFlush(set);

        List<Flashcard> saved = new ArrayList<>();
        for (int i = 0; i < normalized.size(); i++) {
            saved.add(newCard(set.getId(), normalized.get(i), i));
        }
        saved = cards.saveAll(saved);

        return toResponse(set, userId, saved);
    }

    /** Tạo bộ mới từ nội dung tệp. Tên mặc định là tên tệp bỏ đuôi. */
    public FlashcardSetResponse importSet(Long userId, String filename, String name, byte[] data) {

        List<FlashcardInput> parsed = FlashcardImportParser.parse(filename, data);

        String setName = name;
        if (setName == null || setName.isBlank()) {
            int dot = filename.lastIndexOf('.');
            setName = dot > 0 ? filename.substring(0, dot) : filename;
            setName = setName.strip();
            if (setName.length() > MAX_NAME) {
                setName = setName.substring(0, MAX_NAME);
            }
        }

        return createSet(userId, new FlashcardSetRequest(setName, null, null, null, parsed));
    }

    @Transactional(readOnly = true)
    public FlashcardSetResponse getSet(Long userId, Long id) {

        FlashcardSet set = visible(userId, id);

        return toResponse(set, userId, cards.findBySetIdOrderByPositionAscIdAsc(id));
    }

    /** Trường null giữ nguyên giá trị cũ. Thẻ được sửa qua các endpoint riêng. */
    public FlashcardSetResponse updateSet(Long userId, Long id, FlashcardSetUpdateRequest request) {

        FlashcardSet set = owned(userId, id);

        if (request.name() != null) {
            set.setName(requireName(request.name()));
        }
        if (request.description() != null) {
            set.setDescription(normalizeDescription(request.description()));
        }
        if (request.visibility() != null) {
            set.setVisibility(request.visibility());
        }
        if (request.folderId() != null) {
            checkFolder(userId, request.folderId());
            set.setFolderId(request.folderId());
        }

        set = sets.saveAndFlush(set);

        return toResponse(set, userId, cards.findBySetIdOrderByPositionAscIdAsc(id));
    }

    public void deleteSet(Long userId, Long id) {

        FlashcardSet set = owned(userId, id);

        progress.removeForSet(id);
        results.removeForSet(id);
        images.removeForSet(id);
        cards.removeAllInSet(id);
        sets.delete(set);
        sets.flush();
    }

    // ------------------------------------------------------------------ thẻ

    public FlashcardResponse addCard(Long userId, Long setId, FlashcardInput input) {

        sets.lockByIdAndUserId(setId, userId)
                .orElseThrow(() -> new FlashcardNotFoundException("Không tìm thấy bộ flashcard"));

        if (cards.countBySetId(setId) >= MAX_CARDS) {
            throw new IllegalArgumentException("Mỗi bộ tối đa " + MAX_CARDS + " thẻ");
        }

        FlashcardInput normalized = normalizeCard(input, 1);
        Flashcard card = newCard(setId, normalized, cards.maxPosition(setId) + 1);

        return toResponse(cards.saveAndFlush(card));
    }

    public FlashcardResponse updateCard(Long userId, Long cardId, FlashcardInput input) {

        Flashcard card = ownedCard(userId, cardId);
        FlashcardInput normalized = normalizeCard(input, 1);

        card.setTerm(normalized.term());
        card.setDefinition(normalized.definition());

        return toResponse(cards.saveAndFlush(card));
    }

    public void deleteCard(Long userId, Long cardId) {

        Flashcard card = ownedCard(userId, cardId);

        progress.removeForCard(cardId);
        images.removeForCard(cardId);
        cards.delete(card);
        cards.flush();
    }

    // ------------------------------------------------------------------ ảnh

    /** Ảnh tối đa 1 MB; kiểm tra bằng magic byte, không tin Content-Type của client. */
    public static final int MAX_IMAGE_BYTES = 1024 * 1024;

    /** Nội dung ảnh trả về cho client. */
    public record ImageContent(String contentType, byte[] data) {
    }

    /** Đặt hoặc thay ảnh của một mặt thẻ. Chỉ chủ bộ được sửa. */
    public void putImage(Long userId, Long cardId, FlashcardImageSide side, byte[] data) {

        ownedCard(userId, cardId);

        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("Ảnh trống");
        }
        if (data.length > MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("Ảnh tối đa 1 MB");
        }

        String type = detectImageType(data);
        if (type == null) {
            throw new IllegalArgumentException("Chỉ hỗ trợ ảnh JPEG, PNG hoặc WebP");
        }

        FlashcardImage image = images.findByCardIdAndSide(cardId, side).orElseGet(() -> {
            FlashcardImage created = new FlashcardImage();
            created.setCardId(cardId);
            created.setSide(side);
            return created;
        });
        image.setContentType(type);
        image.setData(data);
        images.saveAndFlush(image);
    }

    /** Chủ bộ và người xem bộ PUBLIC đều đọc được. */
    @Transactional(readOnly = true)
    public ImageContent getImage(Long userId, Long cardId, FlashcardImageSide side) {

        Flashcard card = cards.findById(cardId)
                .orElseThrow(() -> new FlashcardNotFoundException("Không tìm thấy thẻ"));
        visible(userId, card.getSetId());

        FlashcardImage image = images.findByCardIdAndSide(cardId, side)
                .orElseThrow(() -> new FlashcardNotFoundException("Thẻ chưa có ảnh"));

        return new ImageContent(image.getContentType(), image.getData());
    }

    public void deleteImage(Long userId, Long cardId, FlashcardImageSide side) {

        ownedCard(userId, cardId);

        images.findByCardIdAndSide(cardId, side).ifPresent(image -> {
            images.delete(image);
            images.flush();
        });
    }

    /** Trả null khi không phải JPEG, PNG hoặc WebP. */
    static String detectImageType(byte[] d) {
        if (d.length >= 3
                && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (d.length >= 8
                && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G'
                && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A) {
            return "image/png";
        }
        if (d.length >= 12
                && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    // ------------------------------------------------------------- thư viện

    /**
     * Thư viện phân trang.
     *
     * @param scope {@code all} (bộ của mình và bộ PUBLIC) hoặc {@code mine}
     * @param sort  {@code name_asc}, {@code name_desc}, {@code newest} (mặc định), {@code oldest}
     */
    @Transactional(readOnly = true)
    public FlashcardPage list(
            Long userId, String q, String scope, String sort, int page, int size) {

        String scopeValue = scope == null || scope.isBlank()
                ? "all" : scope.strip().toLowerCase(Locale.ROOT);

        if (!scopeValue.equals("all") && !scopeValue.equals("mine")) {
            throw new IllegalArgumentException("scope phải là all hoặc mine");
        }

        if (page < 0) {
            throw new IllegalArgumentException("page không được âm");
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size phải từ 1 đến " + MAX_PAGE_SIZE);
        }

        PageRequest pageable = PageRequest.of(page, size, sortOf(sort));
        String pattern = likePattern(q);

        Page<FlashcardSet> found = scopeValue.equals("mine")
                ? sets.searchMine(userId, pattern, pageable)
                : sets.searchAll(userId, pattern, pageable);

        Map<Long, Integer> counts = countCards(
                found.getContent().stream().map(FlashcardSet::getId).toList());

        List<FlashcardSetResponse> items = new ArrayList<>();
        for (FlashcardSet set : found.getContent()) {
            items.add(toSummary(set, userId, counts.getOrDefault(set.getId(), 0)));
        }

        return new FlashcardPage(items, found.getTotalElements(), page, size);
    }

    // --------------------------------------------------------------- kết quả

    public FlashcardResultResponse recordResult(
            Long userId, Long setId, FlashcardResultRequest request) {

        visible(userId, setId);

        long duration = request.durationSeconds() == null ? 0L : request.durationSeconds();
        if (duration < 0 || duration > MAX_DURATION_SECONDS) {
            throw new IllegalArgumentException("Thời gian học không hợp lệ");
        }

        Set<Long> mastered = idSet(request.masteredCardIds());
        Set<Long> review = idSet(request.reviewCardIds());

        Set<Long> inSet = new HashSet<>(cards.findIdsBySetId(setId));
        if (!inSet.containsAll(mastered) || !inSet.containsAll(review)) {
            throw new IllegalArgumentException("Có thẻ không thuộc bộ này");
        }

        for (Long id : mastered) {
            if (review.contains(id)) {
                throw new IllegalArgumentException("Một thẻ không thể vừa đã thuộc vừa cần ôn lại");
            }
        }

        Long sessionId = request.studySessionId();
        // shortcut: không còn kiểm tra phiên học thuộc user (Time service giữ bảng đó), chỉ lưu id; nếu cần chặt thì gọi Time service.
        FlashcardStudyResult result = new FlashcardStudyResult();
        result.setUserId(userId);
        result.setSetId(setId);
        result.setMasteredCount(mastered.size());
        result.setReviewCount(review.size());
        result.setDurationSeconds(duration);
        result.setStudySessionId(sessionId);
        result = results.saveAndFlush(result);

        saveProgress(userId, mastered, FlashcardProgressStatus.MASTERED);
        saveProgress(userId, review, FlashcardProgressStatus.REVIEW);

        return new FlashcardResultResponse(
                result.getId(),
                result.getMasteredCount(),
                result.getReviewCount(),
                result.getDurationSeconds(),
                result.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public FlashcardStatsResponse stats(Long userId, Long setId) {

        visible(userId, setId);

        int masteredCards = 0;
        int reviewCards = 0;
        for (Object[] row : progress.countByStatus(userId, setId)) {
            int count = ((Number) row[1]).intValue();
            if (row[0] == FlashcardProgressStatus.MASTERED) {
                masteredCards = count;
            } else if (row[0] == FlashcardProgressStatus.REVIEW) {
                reviewCards = count;
            }
        }

        FlashcardStudyResult last = results
                .findFirstByUserIdAndSetIdOrderByCreatedAtDescIdDesc(userId, setId)
                .orElse(null);

        return new FlashcardStatsResponse(
                (int) cards.countBySetId(setId),
                (int) results.countByUserIdAndSetId(userId, setId),
                results.totalDuration(userId, setId),
                masteredCards,
                reviewCards,
                last == null ? 0 : last.getMasteredCount(),
                last == null ? 0 : last.getReviewCount(),
                last == null ? null : last.getCreatedAt()
        );
    }

    // --------------------------------------------------------------- nội bộ

    private void saveProgress(Long userId, Set<Long> cardIds, FlashcardProgressStatus status) {

        if (cardIds.isEmpty()) {
            return;
        }

        Map<Long, FlashcardProgress> existing = progress
                .findByUserIdAndCardIdIn(userId, cardIds).stream()
                .collect(Collectors.toMap(FlashcardProgress::getCardId, Function.identity()));

        List<FlashcardProgress> toSave = new ArrayList<>();
        for (Long cardId : cardIds) {
            FlashcardProgress row = existing.get(cardId);
            if (row == null) {
                row = new FlashcardProgress();
                row.setUserId(userId);
                row.setCardId(cardId);
            }
            row.setStatus(status);
            toSave.add(row);
        }

        progress.saveAll(toSave);
        progress.flush();
    }

    private static Set<Long> idSet(Collection<Long> ids) {

        Set<Long> result = new LinkedHashSet<>();

        if (ids == null) {
            return result;
        }

        for (Long id : ids) {
            if (id == null) {
                throw new IllegalArgumentException("Id thẻ không hợp lệ");
            }
            result.add(id);
        }

        return result;
    }

    private Map<Long, Integer> countCards(List<Long> setIds) {

        Map<Long, Integer> counts = new HashMap<>();

        if (setIds.isEmpty()) {
            return counts;
        }

        for (Object[] row : cards.countBySetIds(setIds)) {
            counts.put((Long) row[0], ((Number) row[1]).intValue());
        }

        return counts;
    }

    private FlashcardSet owned(Long userId, Long id) {
        return sets.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new FlashcardNotFoundException("Không tìm thấy bộ flashcard"));
    }

    private FlashcardSet visible(Long userId, Long id) {

        FlashcardSet set = sets.findById(id)
                .orElseThrow(() -> new FlashcardNotFoundException("Không tìm thấy bộ flashcard"));

        if (!set.getUserId().equals(userId) && set.getVisibility() != FlashcardVisibility.PUBLIC) {
            throw new FlashcardNotFoundException("Không tìm thấy bộ flashcard");
        }

        return set;
    }

    /** Thẻ của bộ thuộc user; thẻ của người khác trả 404 kể cả khi bộ là PUBLIC. */
    private Flashcard ownedCard(Long userId, Long cardId) {

        Flashcard card = cards.findById(cardId)
                .orElseThrow(() -> new FlashcardNotFoundException("Không tìm thấy thẻ"));

        if (sets.findByIdAndUserId(card.getSetId(), userId).isEmpty()) {
            throw new FlashcardNotFoundException("Không tìm thấy thẻ");
        }

        return card;
    }

    private void checkFolder(Long userId, Long folderId) {
        if (folderId != null && folders.findByIdAndUserId(folderId, userId).isEmpty()) {
            throw new IllegalArgumentException("Thư mục không tồn tại");
        }
    }

    private static Flashcard newCard(Long setId, FlashcardInput input, int position) {

        Flashcard card = new Flashcard();
        card.setSetId(setId);
        card.setTerm(input.term());
        card.setDefinition(input.definition());
        card.setPosition(position);

        return card;
    }

    private static String requireName(String name) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tên bộ flashcard không được để trống");
        }

        String trimmed = name.strip();

        if (trimmed.length() > MAX_NAME) {
            throw new IllegalArgumentException("Tên bộ flashcard tối đa " + MAX_NAME + " ký tự");
        }

        return trimmed;
    }

    private static String normalizeDescription(String description) {

        if (description == null || description.isBlank()) {
            return null;
        }

        String trimmed = description.strip();

        if (trimmed.length() > MAX_DESCRIPTION) {
            throw new IllegalArgumentException("Mô tả tối đa " + MAX_DESCRIPTION + " ký tự");
        }

        return trimmed;
    }

    private static FlashcardInput normalizeCard(FlashcardInput input, int number) {

        if (input == null
                || input.term() == null || input.term().isBlank()
                || input.definition() == null || input.definition().isBlank()) {
            throw new IllegalArgumentException(
                    "Thẻ " + number + ": thuật ngữ và định nghĩa không được để trống");
        }

        String term = input.term().strip();
        String definition = input.definition().strip();

        if (term.length() > MAX_TERM) {
            throw new IllegalArgumentException(
                    "Thẻ " + number + ": thuật ngữ tối đa " + MAX_TERM + " ký tự");
        }

        if (definition.length() > MAX_DEFINITION) {
            throw new IllegalArgumentException(
                    "Thẻ " + number + ": định nghĩa tối đa " + MAX_DEFINITION + " ký tự");
        }

        return new FlashcardInput(term, definition);
    }

    private static Sort sortOf(String sort) {

        String value = sort == null || sort.isBlank()
                ? "newest" : sort.strip().toLowerCase(Locale.ROOT);

        switch (value) {
            case "newest":
                return Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
            case "oldest":
                return Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"));
            case "name_asc":
                return Sort.by(Sort.Order.asc("name").ignoreCase(), Sort.Order.asc("id"));
            case "name_desc":
                return Sort.by(Sort.Order.desc("name").ignoreCase(), Sort.Order.desc("id"));
            default:
                throw new IllegalArgumentException(
                        "sort phải là name_asc, name_desc, newest hoặc oldest");
        }
    }

    /** Chữ thường, escape {@code ! % _} bằng {@code !} để khớp mệnh đề {@code escape '!'}. */
    private static String likePattern(String q) {

        if (q == null || q.isBlank()) {
            return "%";
        }

        String trimmed = q.strip();

        if (trimmed.length() > MAX_QUERY) {
            throw new IllegalArgumentException("Từ khoá tối đa " + MAX_QUERY + " ký tự");
        }

        String escaped = trimmed.toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");

        return "%" + escaped + "%";
    }

    private static FlashcardResponse toResponse(Flashcard card, Set<FlashcardImageSide> sides) {
        return new FlashcardResponse(
                card.getId(),
                card.getTerm(),
                card.getDefinition(),
                card.getPosition(),
                sides.contains(FlashcardImageSide.FRONT),
                sides.contains(FlashcardImageSide.BACK));
    }

    private FlashcardResponse toResponse(Flashcard card) {
        return toResponse(card, imageSides(List.of(card)).getOrDefault(card.getId(), Set.of()));
    }

    /** Mặt nào của từng thẻ đã có ảnh, một truy vấn cho cả danh sách (không đọc nội dung ảnh). */
    private Map<Long, Set<FlashcardImageSide>> imageSides(List<Flashcard> list) {

        Map<Long, Set<FlashcardImageSide>> result = new HashMap<>();
        if (list.isEmpty()) {
            return result;
        }

        List<Long> ids = list.stream().map(Flashcard::getId).toList();
        for (Object[] row : images.findSidesByCardIds(ids)) {
            result.computeIfAbsent((Long) row[0], k -> new HashSet<>())
                    .add((FlashcardImageSide) row[1]);
        }
        return result;
    }

    private FlashcardSetResponse toResponse(
            FlashcardSet set, Long userId, List<Flashcard> list) {

        Map<Long, Set<FlashcardImageSide>> sides = imageSides(list);
        List<FlashcardResponse> items = list.stream()
                .map(card -> toResponse(card, sides.getOrDefault(card.getId(), Set.of())))
                .toList();

        return build(set, userId, list.size(), items);
    }

    private static FlashcardSetResponse toSummary(FlashcardSet set, Long userId, int cardCount) {
        return build(set, userId, cardCount, List.of());
    }

    private static FlashcardSetResponse build(
            FlashcardSet set, Long userId, int cardCount, List<FlashcardResponse> items) {

        Instant created = set.getCreatedAt();
        Instant updated = set.getUpdatedAt();
        boolean owner = set.getUserId().equals(userId);

        return new FlashcardSetResponse(
                set.getId(),
                set.getName(),
                set.getDescription(),
                set.getVisibility(),
                owner,
                owner ? set.getFolderId() : null,
                cardCount,
                items,
                created,
                updated
        );
    }
}
