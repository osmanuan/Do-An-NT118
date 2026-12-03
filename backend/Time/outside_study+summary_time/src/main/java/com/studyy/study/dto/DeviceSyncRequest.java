package com.studyy.study.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Đẩy hàng loạt từ lịch thiết bị: sự kiện mới/sửa và các externalId đã bị xoá. */
public record DeviceSyncRequest(

        @Valid
        List<DeviceEventRequest> events,

        List<@NotBlank @Size(max = 128, message = "externalId tối đa 128 ký tự") String> deletedExternalIds
) {
}
