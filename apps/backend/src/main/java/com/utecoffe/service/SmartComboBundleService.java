package com.utecoffe.service;

import com.utecoffe.dto.response.SmartComboBundleDto;

public interface SmartComboBundleService {
    SmartComboBundleDto synthesizeParetoCombos(int limit);
}
