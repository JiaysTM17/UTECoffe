package com.utecoffe.service;

import com.utecoffe.dto.response.SopSequenceAlignmentDto;

public interface KdsSequenceAlignmentService {
    SopSequenceAlignmentDto alignBaristaSopSequence(String drinkType);
}
