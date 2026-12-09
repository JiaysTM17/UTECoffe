package com.utecoffe.service;

import com.utecoffe.dto.response.AgglomerativeClusterDto;

public interface AgglomerativeFlavorClusterService {
    AgglomerativeClusterDto buildWardFlavorDendrogram(int targetClusters);
}
