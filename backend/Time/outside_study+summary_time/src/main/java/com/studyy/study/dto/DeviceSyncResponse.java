package com.studyy.study.dto;

import java.util.List;

public record DeviceSyncResponse(List<DeviceSyncMapping> mappings, int deleted) {
}
