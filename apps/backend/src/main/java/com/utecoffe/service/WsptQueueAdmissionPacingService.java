package com.utecoffe.service;

import com.utecoffe.dto.response.WsptAdmissionPacingDto;

public interface WsptQueueAdmissionPacingService {
    WsptAdmissionPacingDto scheduleWsptAdmission(Long storeId);
}
