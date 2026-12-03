package com.studyy.study.dto;

import java.util.UUID;

/** Ánh xạ id của lịch thiết bị sang id sự kiện trên server. */
public record DeviceSyncMapping(String externalId, UUID id) {
}
