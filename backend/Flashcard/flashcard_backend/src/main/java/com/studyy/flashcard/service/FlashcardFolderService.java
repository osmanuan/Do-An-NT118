package com.studyy.flashcard.service;

import com.studyy.flashcard.dto.FlashcardFolderResponse;
import com.studyy.flashcard.entity.FlashcardFolder;
import com.studyy.flashcard.exception.FlashcardNotFoundException;
import com.studyy.flashcard.repository.FlashcardFolderRepository;
import com.studyy.flashcard.repository.FlashcardSetRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class FlashcardFolderService {

    private static final int MAX_NAME = 100;
    static final int MAX_FOLDERS_PER_USER = 50;

    private final FlashcardFolderRepository folders;
    private final FlashcardSetRepository sets;

    public FlashcardFolderService(FlashcardFolderRepository folders, FlashcardSetRepository sets) {
        this.folders = folders;
        this.sets = sets;
    }

    @Transactional(readOnly = true)
    public List<FlashcardFolderResponse> list(Long userId) {
        return folders.findByUserIdOrderByCreatedAtAscIdAsc(userId).stream()
                .map(FlashcardFolderService::toResponse)
                .toList();
    }

    public FlashcardFolderResponse create(Long userId, String name) {

        if (folders.countByUserId(userId) >= MAX_FOLDERS_PER_USER) {
            throw new IllegalArgumentException(
                    "Mỗi người dùng tối đa " + MAX_FOLDERS_PER_USER + " thư mục");
        }

        FlashcardFolder folder = new FlashcardFolder();
        folder.setUserId(userId);
        folder.setName(requireName(name));

        return toResponse(folders.saveAndFlush(folder));
    }

    public FlashcardFolderResponse rename(Long userId, Long id, String name) {

        FlashcardFolder folder = owned(userId, id);
        folder.setName(requireName(name));

        return toResponse(folders.saveAndFlush(folder));
    }

    /** Xoá thư mục; các bộ bên trong được giữ lại và trở về không thuộc thư mục nào. */
    public void delete(Long userId, Long id) {

        FlashcardFolder folder = owned(userId, id);

        sets.clearFolder(id, userId);
        folders.delete(folder);
        folders.flush();
    }

    private FlashcardFolder owned(Long userId, Long id) {
        return folders.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new FlashcardNotFoundException("Không tìm thấy thư mục"));
    }

    private static String requireName(String name) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tên thư mục không được để trống");
        }

        String trimmed = name.strip();

        if (trimmed.length() > MAX_NAME) {
            throw new IllegalArgumentException("Tên thư mục tối đa " + MAX_NAME + " ký tự");
        }

        return trimmed;
    }

    private static FlashcardFolderResponse toResponse(FlashcardFolder folder) {
        return new FlashcardFolderResponse(folder.getId(), folder.getName());
    }
}
