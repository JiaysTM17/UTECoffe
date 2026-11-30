package com.utecoffe.service;

import com.utecoffe.dto.response.MenuPageRankReportDto;

public interface PageRankMenuInfluenceService {
    MenuPageRankReportDto rankMenuTrafficAnchors(int topK);
}
