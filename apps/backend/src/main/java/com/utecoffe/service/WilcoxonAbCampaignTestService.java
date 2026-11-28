package com.utecoffe.service;

import com.utecoffe.dto.response.CampaignAbSignificanceDto;

public interface WilcoxonAbCampaignTestService {
    CampaignAbSignificanceDto evaluatePromoLiftMannWhitney();
}
