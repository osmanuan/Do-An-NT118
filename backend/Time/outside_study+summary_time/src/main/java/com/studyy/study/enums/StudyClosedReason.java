package com.studyy.study.enums;

/**
 * Ly do mot phien hoc duoc dong lai.
 *
 * <p>Truoc khi co truong nay, cung mot trang thai WAITING co the ket thuc
 * thanh COMPLETED (goi /end) hoac CANCELLED (logout) — hai duong cho ra hai
 * ket qua khac nhau. Truong nay ghi lai duong nao da dong phien.
 */
public enum StudyClosedReason {

    /** Nguoi dung chu dong bam ket thuc. */
    MANUAL,

    /** Dong tu dong khi dang xuat. */
    LOGOUT,

    /** Dong boi job quet phien treo (app bi kill / mat mang / het pin). */
    STALE
}
