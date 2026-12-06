package com.studyy.group.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GroupServiceFileRulesTest {

    @Test
    void onlyConcreteImageTypesKeepTheirType() {
        assertEquals("image/png", GroupService.safeContentType("image/png"));
        assertEquals("image/jpeg", GroupService.safeContentType("IMAGE/JPEG; charset=binary"));
        assertEquals("image/webp", GroupService.safeContentType(" image/webp "));
    }

    @Test
    void dangerousOrVagueTypesBecomeOctetStream() {
        String octet = "application/octet-stream";
        assertEquals(octet, GroupService.safeContentType(null));
        assertEquals(octet, GroupService.safeContentType(""));
        assertEquals(octet, GroupService.safeContentType("text/html"));
        assertEquals(octet, GroupService.safeContentType("image/svg+xml"));
        assertEquals(octet, GroupService.safeContentType("image/*"));
        assertEquals(octet, GroupService.safeContentType("application/pdf"));
    }

    @Test
    void fileNameKeepsOnlyTheLastSegmentWithoutControlOrBidiCharacters() {
        assertEquals("passwd", GroupService.cleanFileName("../../etc/passwd"));
        assertEquals("c.txt", GroupService.cleanFileName("a\\b\\c.txt"));
        assertEquals("tep", GroupService.cleanFileName(".."));
        assertEquals("tep", GroupService.cleanFileName("   "));
        assertEquals("tep", GroupService.cleanFileName(null));
        // U+202E (dao chieu chu) dung de gia mao duoi tep.
        assertEquals("evil_fdp.exe", GroupService.cleanFileName("evil‮fdp.exe"));
        assertEquals("a_b", GroupService.cleanFileName("a\u0007b"));
    }

    @Test
    void longFileNameIsTruncatedToTwoHundred() {
        assertEquals(200, GroupService.cleanFileName("x".repeat(500)).length());
    }
}
