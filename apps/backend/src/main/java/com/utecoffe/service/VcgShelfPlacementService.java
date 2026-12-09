package com.utecoffe.service;

import com.utecoffe.dto.response.VcgShelfAuctionDto;

public interface VcgShelfPlacementService {
    VcgShelfAuctionDto allocateSponsoredShelfVcg(String campaignWindow);
}
