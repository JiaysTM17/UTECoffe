package com.utecoffe.service;

import com.utecoffe.dto.response.StreamingSketchReportDto;

public interface StreamingSketchAnalyticsService {
    StreamingSketchReportDto computeStreamSketches(int topK);
}
