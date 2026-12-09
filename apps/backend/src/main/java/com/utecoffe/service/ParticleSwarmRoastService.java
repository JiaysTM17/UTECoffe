package com.utecoffe.service;

import com.utecoffe.dto.response.ParticleSwarmRoastDto;

public interface ParticleSwarmRoastService {
    ParticleSwarmRoastDto optimizeDrumProfilePso(String roastOrigin, int iterations);
}
