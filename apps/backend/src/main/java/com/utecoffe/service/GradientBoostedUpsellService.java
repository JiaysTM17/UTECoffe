package com.utecoffe.service;

import com.utecoffe.dto.response.GbdpUpsellPropensityDto;

public interface GradientBoostedUpsellService {
    GbdpUpsellPropensityDto scoreCartUpsellPropensity(int numTrees);
}
