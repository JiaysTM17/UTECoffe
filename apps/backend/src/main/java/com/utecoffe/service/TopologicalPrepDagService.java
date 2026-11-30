package com.utecoffe.service;

import com.utecoffe.dto.response.PrepDagCriticalPathDto;

public interface TopologicalPrepDagService {
    PrepDagCriticalPathDto computeRecipeCriticalPath(String drinkName);
}
