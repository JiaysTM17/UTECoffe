package com.utecoffe.service;

import com.utecoffe.dto.response.NelderMeadPourOverDto;

public interface NelderMeadBrewService {
    NelderMeadPourOverDto optimizePourOverSimplex(String dripperProfile);
}
