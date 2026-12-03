package com.studyy.flashcard.service;

import com.studyy.flashcard.dto.FlashcardInput;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FlashcardImportParserTest {

    private static List<FlashcardInput> parse(String name, String text) {
        return FlashcardImportParser.parse(name, text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void textSplitsOnSpacedHyphenAndStripsBullets() {

        List<FlashcardInput> cards = parse("bo.md", """
                # Tieu de bo bi bo qua

                - apple - qua tao
                * 2. dog - con cho
                3) cat - con meo
                """);

        assertEquals(3, cards.size());
        assertEquals("apple", cards.get(0).term());
        assertEquals("qua tao", cards.get(0).definition());
        assertEquals("2. dog", cards.get(1).term());
        assertEquals("cat", cards.get(2).term());
    }

    @Test
    void hyphenInsideTermIsKeptWhenSeparatorHasSpaces() {

        List<FlashcardInput> cards = parse("a.txt", "e-mail - thu dien tu");

        assertEquals("e-mail", cards.get(0).term());
        assertEquals("thu dien tu", cards.get(0).definition());
    }

    @Test
    void fallsBackToFirstHyphenWithoutSpaces() {

        List<FlashcardInput> cards = parse("a.txt", "cat-con meo");

        assertEquals("cat", cards.get(0).term());
        assertEquals("con meo", cards.get(0).definition());
    }

    @Test
    void csvHandlesQuotesHeaderAndBom() {

        List<FlashcardInput> cards = parse("a.csv", "\uFEFFterm,definition\n"
                + "\"a, b\",\"noi \"\"dung\"\"\"\n"
                + "x,y\n");

        assertEquals(2, cards.size());
        assertEquals("a, b", cards.get(0).term());
        assertEquals("noi \"dung\"", cards.get(0).definition());
        assertEquals("x", cards.get(1).term());
    }

    @Test
    void rejectsUnsupportedExtension() {

        assertThrows(IllegalArgumentException.class, () -> parse("a.pdf", "x - y"));
        assertThrows(IllegalArgumentException.class, () -> parse("a.xlsx", "x - y"));
        assertThrows(IllegalArgumentException.class, () -> parse("khong-co-duoi", "x - y"));
    }

    @Test
    void reportsLineNumberOfBadLine() {

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> parse("a.txt", "a - b\n\nkhong co phan cach\n"));

        assertTrue(ex.getMessage().contains("3"), ex.getMessage());
    }

    @Test
    void blankLinesAreSkippedWithoutBuildingRows() {

        String blanks = "\n".repeat(200_000);

        List<FlashcardInput> cards = parse("a.csv", blanks + "a,b\n" + blanks + "c,d\n");

        assertEquals(2, cards.size());
        assertThrows(IllegalArgumentException.class, () -> parse("a.csv", blanks));
    }

    @Test
    void rejectsOversizedCellAndTooManyCsvRows() {

        String longCell = "x".repeat(5_000);
        assertThrows(IllegalArgumentException.class, () -> parse("a.csv", "a," + longCell + "\n"));

        StringBuilder rows = new StringBuilder();
        for (int i = 0; i < FlashcardImportParser.MAX_CARDS + 5; i++) {
            rows.append("t").append(i).append(",d\n");
        }
        assertThrows(IllegalArgumentException.class, () -> parse("a.csv", rows.toString()));
    }

    @Test
    void rejectsEmptyAndOversizedFiles() {

        assertThrows(IllegalArgumentException.class, () -> parse("a.txt", "\n\n"));

        StringBuilder many = new StringBuilder();
        for (int i = 0; i < FlashcardImportParser.MAX_CARDS + 1; i++) {
            many.append("t").append(i).append(" - d\n");
        }
        assertThrows(IllegalArgumentException.class, () -> parse("a.txt", many.toString()));

        byte[] huge = new byte[FlashcardImportParser.MAX_BYTES + 1];
        assertThrows(IllegalArgumentException.class,
                () -> FlashcardImportParser.parse("a.txt", huge));
    }
}
