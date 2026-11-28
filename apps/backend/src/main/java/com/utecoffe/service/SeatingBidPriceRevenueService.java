package com.utecoffe.service;

import com.utecoffe.dto.response.TableBidPriceControlDto;

public interface SeatingBidPriceRevenueService {
    TableBidPriceControlDto computeBidPriceGating(Long storeId);
}
