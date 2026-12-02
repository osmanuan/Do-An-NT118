package com.example.demo.exception;

/**
 * Email da thuoc mot tai khoan khac.
 *
 * <p>He thong khong tu dong gop tai khoan theo email (xem database/schema.sql):
 * nguoi dung phai dang nhap bang cach khac de dung tai khoan cu. Tra 409 de
 * phan biet voi loi du lieu khong hop le (400).
 */
public class EmailAlreadyUsedException extends RuntimeException {

    public EmailAlreadyUsedException(String message) {
        super(message);
    }
}
