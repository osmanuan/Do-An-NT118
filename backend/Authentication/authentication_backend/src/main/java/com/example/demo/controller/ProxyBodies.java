package com.example.demo.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/** Kiem tra body da doc du truoc khi chuyen tiep, de request bi ngat giua chung khong duoc luu. */
final class ProxyBodies {

    private ProxyBodies() {
    }

    /** Body ngan hon Content-Length khai bao nghia la client ngat ket noi giua chung. */
    static boolean truncated(HttpServletRequest request, byte[] body) {
        long declared = request.getContentLengthLong();
        return declared >= 0 && body.length < declared;
    }

    static ResponseEntity<byte[]> incomplete() {
        byte[] json = ("{\"success\":false,"
                + "\"message\":\"Yêu cầu bị ngắt giữa chừng, dữ liệu chưa được lưu. Vui lòng thử lại.\","
                + "\"data\":null}").getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON).body(json);
    }
}
