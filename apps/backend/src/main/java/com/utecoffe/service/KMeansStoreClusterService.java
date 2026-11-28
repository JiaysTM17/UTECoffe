package com.utecoffe.service;

import com.utecoffe.dto.response.StoreTopologyClustersDto;

public interface KMeansStoreClusterService {
    StoreTopologyClustersDto clusterStoreArchetypes(int kClusters);
}
