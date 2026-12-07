package com.utecoffe.service;

import com.utecoffe.dto.response.Exp3StoreRoutingDto;

public interface Exp3AdversarialStoreRouterService {
    Exp3StoreRoutingDto routeAdversarialOrdersExp3(double gamma, int rounds);
}
