package com.utecoffe.service;

import com.utecoffe.dto.response.AcousticFirstCrackDto;

public interface AcousticRoastSpectralService {
    AcousticFirstCrackDto analyzeFirstCrackSpectrum(int sampleWindowSize);
}
