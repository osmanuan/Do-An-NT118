package com.studyy.flashcard.service;

import com.studyy.flashcard.dto.FlashcardFolderResponse;
import com.studyy.flashcard.dto.FlashcardInput;
import com.studyy.flashcard.dto.FlashcardPage;
import com.studyy.flashcard.dto.FlashcardResponse;
import com.studyy.flashcard.dto.FlashcardResultRequest;
import com.studyy.flashcard.dto.FlashcardSetRequest;
import com.studyy.flashcard.dto.FlashcardSetResponse;
import com.studyy.flashcard.dto.FlashcardSetUpdateRequest;
import com.studyy.flashcard.dto.FlashcardStatsResponse;
import com.studyy.flashcard.enums.FlashcardImageSide;
import com.studyy.flashcard.enums.FlashcardVisibility;
import com.studyy.flashcard.exception.FlashcardNotFoundException;
import com.studyy.flashcard.repository.FlashcardImageRepository;
import com.studyy.flashcard.repository.FlashcardRepository;
import com.studyy.flashcard.repository.FlashcardSetRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FlashcardServiceTest {

    private static final Long USER = 9001L;
    private static final Long OTHER = 9002L;

    @Autowired
    private FlashcardService service;

    @Autowired
    private FlashcardFolderService folders;

    @Autowired
    private FlashcardSetRepository sets;

    @Autowired
    private FlashcardRepository cards;

    @Autowired
    private FlashcardImageRepository imageRepository;

    @BeforeEach
    void cleanUp() {
        sets.deleteAll();
    }

    private static FlashcardInput card(String term, String definition) {
        return new FlashcardInput(term, definition);
    }

    private FlashcardSetResponse create(Long user, String name, FlashcardVisibility visibility, int cardCount) {
        List<FlashcardInput> input = new ArrayList<>();
        for (int i = 1; i <= cardCount; i++) {
            input.add(card("t" + i, "d" + i));
        }
        return service.createSet(user, new FlashcardSetRequest(name, null, visibility, null, input));
    }

    // ------------------------------------------------------------- set

    @Test
    void createDefaultsToPrivateAndKeepsCardOrder() {

        FlashcardSetResponse created = service.createSet(USER, new FlashcardSetRequest(
                "  Tu vung  ", "mo ta", null, null,
                List.of(card("b", "2"), card("a", "1"))));

        assertEquals("Tu vung", created.name());
        assertEquals(FlashcardVisibility.PRIVATE, created.visibility());
        assertTrue(created.owner());
        assertEquals(2, created.cardCount());
        assertEquals("b", created.cards().get(0).term());
        assertEquals("a", created.cards().get(1).term());
    }

    @Test
    void privateSetIsHiddenFromOthersButPublicIsReadable() {

        FlashcardSetResponse priv = create(USER, "rieng", FlashcardVisibility.PRIVATE, 1);
        FlashcardSetResponse pub = create(USER, "chung", FlashcardVisibility.PUBLIC, 1);

        assertThrows(FlashcardNotFoundException.class, () -> service.getSet(OTHER, priv.id()));

        FlashcardSetResponse seen = service.getSet(OTHER, pub.id());
        assertFalse(seen.owner());
        assertEquals(1, seen.cards().size());
    }

    @Test
    void othersCannotModifyEvenPublicSets() {

        FlashcardSetResponse pub = create(USER, "chung", FlashcardVisibility.PUBLIC, 1);
        Long cardId = pub.cards().get(0).id();

        assertThrows(FlashcardNotFoundException.class, () -> service.updateSet(OTHER, pub.id(),
                new FlashcardSetUpdateRequest("x", null, null, null)));
        assertThrows(FlashcardNotFoundException.class, () -> service.deleteSet(OTHER, pub.id()));
        assertThrows(FlashcardNotFoundException.class,
                () -> service.addCard(OTHER, pub.id(), card("a", "b")));
        assertThrows(FlashcardNotFoundException.class,
                () -> service.updateCard(OTHER, cardId, card("a", "b")));
        assertThrows(FlashcardNotFoundException.class, () -> service.deleteCard(OTHER, cardId));
    }

    @Test
    void updateChangesMetadataOnly() {

        FlashcardSetResponse created = create(USER, "cu", FlashcardVisibility.PRIVATE, 2);

        FlashcardSetResponse updated = service.updateSet(USER, created.id(),
                new FlashcardSetUpdateRequest("moi", "mo ta", FlashcardVisibility.PUBLIC, null));

        assertEquals("moi", updated.name());
        assertEquals(FlashcardVisibility.PUBLIC, updated.visibility());
        assertEquals(2, updated.cardCount());
    }

    @Test
    void deleteRemovesCards() {

        FlashcardSetResponse created = create(USER, "xoa", FlashcardVisibility.PRIVATE, 3);

        service.deleteSet(USER, created.id());

        assertEquals(0, cards.count());
        assertTrue(sets.findById(created.id()).isEmpty());
    }

    @Test
    void rejectsBlankNameAndTooManyCards() {

        assertThrows(IllegalArgumentException.class,
                () -> create(USER, "   ", FlashcardVisibility.PRIVATE, 1));
        assertThrows(IllegalArgumentException.class,
                () -> create(USER, "qua nhieu", FlashcardVisibility.PRIVATE, 501));
    }

    // ------------------------------------------------------------ cards

    @Test
    void addUpdateDeleteCard() {

        FlashcardSetResponse set = create(USER, "bo", FlashcardVisibility.PRIVATE, 1);

        FlashcardResponse added = service.addCard(USER, set.id(), card("moi", "new"));
        assertEquals(2, service.getSet(USER, set.id()).cardCount());
        assertEquals(1, added.position());

        FlashcardResponse edited = service.updateCard(USER, added.id(), card("sua", "edit"));
        assertEquals("sua", edited.term());

        service.deleteCard(USER, added.id());
        assertEquals(1, service.getSet(USER, set.id()).cardCount());
    }

    @Test
    void addCardRespectsLimit() {

        FlashcardSetResponse set = create(USER, "day", FlashcardVisibility.PRIVATE, 500);

        assertThrows(IllegalArgumentException.class,
                () -> service.addCard(USER, set.id(), card("a", "b")));
    }

    @Test
    void perUserLimitsOnSetsAndFolders() {

        for (int i = 0; i < FlashcardService.MAX_SETS_PER_USER; i++) {
            create(USER, "b" + i, FlashcardVisibility.PRIVATE, 0);
        }
        assertThrows(IllegalArgumentException.class,
                () -> create(USER, "thua", FlashcardVisibility.PRIVATE, 0));
        create(OTHER, "van tao duoc", FlashcardVisibility.PRIVATE, 0);

        for (int i = 0; i < FlashcardFolderService.MAX_FOLDERS_PER_USER; i++) {
            folders.create(USER, "f" + i);
        }
        assertThrows(IllegalArgumentException.class, () -> folders.create(USER, "thua"));
    }

    @Test
    void folderIdIsHiddenFromOtherUsersOnPublicSets() {

        FlashcardFolderResponse folder = folders.create(USER, "rieng tu");
        FlashcardSetResponse set = service.createSet(USER, new FlashcardSetRequest(
                "chung", null, FlashcardVisibility.PUBLIC, folder.id(), List.of(card("a", "b"))));

        assertEquals(folder.id(), service.getSet(USER, set.id()).folderId());
        assertNull(service.getSet(OTHER, set.id()).folderId());
    }

    // ------------------------------------------------------------- list

    @Test
    void listFiltersByScopeAndQuery() {

        create(USER, "Tieng Anh", FlashcardVisibility.PRIVATE, 1);
        create(OTHER, "Tieng Anh chung", FlashcardVisibility.PUBLIC, 2);
        create(OTHER, "Tieng Anh rieng", FlashcardVisibility.PRIVATE, 1);
        create(USER, "Toan", FlashcardVisibility.PRIVATE, 1);

        FlashcardPage mine = service.list(USER, null, "mine", null, 0, 20);
        FlashcardPage all = service.list(USER, null, "all", "name_asc", 0, 20);
        FlashcardPage english = service.list(USER, "  tIENG anh ", "all", "name_asc", 0, 20);

        assertEquals(2, mine.total());
        assertEquals(3, all.total());
        assertEquals(2, english.total());
        assertEquals("Tieng Anh", english.items().get(0).name());
        assertEquals(2, english.items().get(1).cardCount());
    }

    @Test
    void listMatchesDescriptionAndEscapesWildcards() {

        service.createSet(USER, new FlashcardSetRequest(
                "A", "gom 100% tu vung", null, null, List.of()));
        create(USER, "B", FlashcardVisibility.PRIVATE, 0);

        assertEquals(1, service.list(USER, "100%", "mine", null, 0, 20).total());
        assertEquals(0, service.list(USER, "%", "mine", null, 0, 20).total() - 1);
        assertEquals(0, service.list(USER, "_", "mine", null, 0, 20).total());
    }

    @Test
    void listSortsAndPages() {

        create(USER, "b", FlashcardVisibility.PRIVATE, 0);
        create(USER, "C", FlashcardVisibility.PRIVATE, 0);
        create(USER, "a", FlashcardVisibility.PRIVATE, 0);

        assertEquals("a", service.list(USER, null, "mine", "name_asc", 0, 20).items().get(0).name());
        assertEquals("C", service.list(USER, null, "mine", "name_desc", 0, 20).items().get(0).name());
        assertEquals("a", service.list(USER, null, "mine", "newest", 0, 20).items().get(0).name());
        assertEquals("b", service.list(USER, null, "mine", "oldest", 0, 20).items().get(0).name());

        FlashcardPage second = service.list(USER, null, "mine", "name_asc", 1, 2);
        assertEquals(1, second.items().size());
        assertEquals(3, second.total());
    }

    @Test
    void listRejectsBadArguments() {

        assertThrows(IllegalArgumentException.class, () -> service.list(USER, null, "xyz", null, 0, 20));
        assertThrows(IllegalArgumentException.class, () -> service.list(USER, null, "all", "zzz", 0, 20));
        assertThrows(IllegalArgumentException.class, () -> service.list(USER, null, "all", null, -1, 20));
        assertThrows(IllegalArgumentException.class, () -> service.list(USER, null, "all", null, 0, 51));
        assertThrows(IllegalArgumentException.class, () -> service.list(USER, null, "all", null, 0, 0));
    }

    // ----------------------------------------------------------- import

    @Test
    void importCreatesSetFromFile() {

        FlashcardSetResponse set = service.importSet(USER, "ghi-chu.txt", null,
                "a - 1\nb - 2\n".getBytes(StandardCharsets.UTF_8));

        assertEquals("ghi-chu", set.name());
        assertEquals(2, set.cardCount());
    }

    // ----------------------------------------------------------- result

    @Test
    void resultUpdatesProgressAndStats() {

        FlashcardSetResponse set = create(USER, "hoc", FlashcardVisibility.PRIVATE, 4);
        List<Long> ids = set.cards().stream().map(FlashcardResponse::id).toList();

        service.recordResult(USER, set.id(), new FlashcardResultRequest(
                List.of(ids.get(0), ids.get(1)), List.of(ids.get(2), ids.get(3)), 120L, null));
        service.recordResult(USER, set.id(), new FlashcardResultRequest(
                List.of(ids.get(0), ids.get(2)), List.of(ids.get(1)), 60L, null));

        FlashcardStatsResponse stats = service.stats(USER, set.id());

        assertEquals(4, stats.cardCount());
        assertEquals(2, stats.attempts());
        assertEquals(180L, stats.totalDurationSeconds());
        assertEquals(2, stats.masteredCards());
        assertEquals(2, stats.reviewCards());
        assertEquals(2, stats.lastMastered());
        assertEquals(1, stats.lastReview());
    }

    @Test
    void resultIsPerUserAndAllowedOnPublicSet() {

        FlashcardSetResponse pub = create(USER, "chung", FlashcardVisibility.PUBLIC, 2);
        Long first = pub.cards().get(0).id();

        service.recordResult(OTHER, pub.id(),
                new FlashcardResultRequest(List.of(first), List.of(), 10L, null));

        assertEquals(1, service.stats(OTHER, pub.id()).masteredCards());
        assertEquals(0, service.stats(USER, pub.id()).masteredCards());
    }

    @Test
    void resultValidatesInput() {

        FlashcardSetResponse set = create(USER, "hoc", FlashcardVisibility.PRIVATE, 2);
        FlashcardSetResponse another = create(USER, "khac", FlashcardVisibility.PRIVATE, 1);
        Long mine = set.cards().get(0).id();
        Long foreign = another.cards().get(0).id();

        assertThrows(IllegalArgumentException.class, () -> service.recordResult(USER, set.id(),
                new FlashcardResultRequest(List.of(foreign), List.of(), 1L, null)));
        assertThrows(IllegalArgumentException.class, () -> service.recordResult(USER, set.id(),
                new FlashcardResultRequest(List.of(mine), List.of(mine), 1L, null)));
        assertThrows(IllegalArgumentException.class, () -> service.recordResult(USER, set.id(),
                new FlashcardResultRequest(List.of(mine), List.of(), -5L, null)));

        FlashcardSetResponse priv = create(OTHER, "rieng", FlashcardVisibility.PRIVATE, 1);
        assertThrows(FlashcardNotFoundException.class, () -> service.recordResult(USER, priv.id(),
                new FlashcardResultRequest(List.of(), List.of(), 1L, null)));
    }

    // ---------------------------------------------------------- folders

    @Test
    void folderLifecycleAndSetAssignment() {

        FlashcardFolderResponse folder = folders.create(USER, "  Hoc ky 1 ");
        assertEquals("Hoc ky 1", folder.name());

        FlashcardSetResponse set = service.createSet(USER, new FlashcardSetRequest(
                "trong thu muc", null, null, folder.id(), List.of()));
        assertEquals(folder.id(), set.folderId());

        assertEquals("Doi ten", folders.rename(USER, folder.id(), "Doi ten").name());
        assertEquals(1, folders.list(USER).size());

        folders.delete(USER, folder.id());

        assertTrue(folders.list(USER).isEmpty());
        assertNull(service.getSet(USER, set.id()).folderId());
    }

    @Test
    void foldersAreScopedPerUser() {

        FlashcardFolderResponse folder = folders.create(OTHER, "cua nguoi khac");

        assertThrows(IllegalArgumentException.class, () -> service.createSet(USER,
                new FlashcardSetRequest("x", null, null, folder.id(), List.of())));
        assertThrows(FlashcardNotFoundException.class, () -> folders.rename(USER, folder.id(), "x"));
        assertThrows(FlashcardNotFoundException.class, () -> folders.delete(USER, folder.id()));
        assertTrue(folders.list(USER).isEmpty());
    }

    // ------------------------------------------------------------- anh

    private static byte[] png() {
        return new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
    }

    private Long firstCardId(FlashcardSetResponse set) {
        return set.cards().get(0).id();
    }

    @Test
    void imageRoundTripAndFlagsInResponse() {

        FlashcardSetResponse set = create(USER, "anh", FlashcardVisibility.PRIVATE, 1);
        Long cardId = firstCardId(set);

        assertFalse(set.cards().get(0).hasFrontImage());

        service.putImage(USER, cardId, FlashcardImageSide.FRONT, png());

        FlashcardService.ImageContent image = service.getImage(USER, cardId, FlashcardImageSide.FRONT);
        assertEquals("image/png", image.contentType());
        assertArrayEquals(png(), image.data());

        FlashcardResponse card = service.getSet(USER, set.id()).cards().get(0);
        assertTrue(card.hasFrontImage());
        assertFalse(card.hasBackImage());

        // Ghi de thay vi tao dong thu hai
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 9};
        service.putImage(USER, cardId, FlashcardImageSide.FRONT, jpeg);
        assertEquals("image/jpeg", service.getImage(USER, cardId, FlashcardImageSide.FRONT).contentType());

        service.deleteImage(USER, cardId, FlashcardImageSide.FRONT);
        assertThrows(FlashcardNotFoundException.class,
                () -> service.getImage(USER, cardId, FlashcardImageSide.FRONT));
        assertFalse(service.getSet(USER, set.id()).cards().get(0).hasFrontImage());
    }

    @Test
    void imageRejectsInvalidContent() {

        Long cardId = firstCardId(create(USER, "anh", FlashcardVisibility.PRIVATE, 1));

        assertThrows(IllegalArgumentException.class,
                () -> service.putImage(USER, cardId, FlashcardImageSide.BACK, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> service.putImage(
                USER, cardId, FlashcardImageSide.BACK, "<svg/>".getBytes(StandardCharsets.UTF_8)));

        byte[] tooBig = new byte[FlashcardService.MAX_IMAGE_BYTES + 1];
        System.arraycopy(png(), 0, tooBig, 0, png().length);
        assertThrows(IllegalArgumentException.class,
                () -> service.putImage(USER, cardId, FlashcardImageSide.BACK, tooBig));
    }

    @Test
    void imageAccessFollowsSetVisibility() {

        Long publicCard = firstCardId(create(USER, "chung", FlashcardVisibility.PUBLIC, 1));
        Long privateCard = firstCardId(create(USER, "rieng", FlashcardVisibility.PRIVATE, 1));
        service.putImage(USER, publicCard, FlashcardImageSide.FRONT, png());
        service.putImage(USER, privateCard, FlashcardImageSide.FRONT, png());

        assertEquals("image/png",
                service.getImage(OTHER, publicCard, FlashcardImageSide.FRONT).contentType());
        assertThrows(FlashcardNotFoundException.class,
                () -> service.getImage(OTHER, privateCard, FlashcardImageSide.FRONT));

        assertThrows(FlashcardNotFoundException.class,
                () -> service.putImage(OTHER, publicCard, FlashcardImageSide.BACK, png()));
        assertThrows(FlashcardNotFoundException.class,
                () -> service.deleteImage(OTHER, publicCard, FlashcardImageSide.FRONT));
    }

    @Test
    void deletingCardOrSetRemovesImages() {

        FlashcardSetResponse set = create(USER, "anh", FlashcardVisibility.PRIVATE, 2);
        Long first = set.cards().get(0).id();
        Long second = set.cards().get(1).id();
        service.putImage(USER, first, FlashcardImageSide.FRONT, png());
        service.putImage(USER, second, FlashcardImageSide.BACK, png());
        assertEquals(2, imageRepository.count());

        service.deleteCard(USER, first);
        assertEquals(1, imageRepository.count());

        service.deleteSet(USER, set.id());
        assertEquals(0, imageRepository.count());
    }
}
