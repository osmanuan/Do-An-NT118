package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GroupProxyControllerTest {

    @Test
    void onlyFileUploadEndpointGetsLargeBody() {
        assertEquals(GroupProxyController.FILE_BODY_LIMIT,
                GroupProxyController.bodyLimit("POST", "/api/v1/groups/12/messages/files"));
    }

    @Test
    void everythingElseKeepsSmallJsonLimit() {
        int small = 16 * 1024;
        assertEquals(small, GroupProxyController.bodyLimit("POST", "/api/v1/groups/12/messages"));
        assertEquals(small, GroupProxyController.bodyLimit("GET", "/api/v1/groups/12/messages/files"));
        assertEquals(small, GroupProxyController.bodyLimit("POST", "/api/v1/groups"));
        assertEquals(small, GroupProxyController.bodyLimit("POST", "/api/v1/groups/x/messages/files"));
        assertEquals(small, GroupProxyController.bodyLimit("DELETE", "/api/v1/groups/12/messages/5"));
    }
}
