package com.utecoffe.service.impl;

import com.utecoffe.dto.response.DynamicPricingResultDto;
import com.utecoffe.entity.Category;
import com.utecoffe.entity.Product;
import com.utecoffe.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DynamicPricingServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private DynamicPricingServiceImpl dynamicPricingService;

    @Test
    void evaluateStorewidePricing_shouldAvoidNPlusOneFindById() {
        Category coffeeCat = Category.builder().id(1L).slug("ca-phe").name("Cà phê").build();
        Product p1 = Product.builder().id(10L).name("Espresso").basePrice(new BigDecimal("45000")).category(coffeeCat).build();
        Product p2 = Product.builder().id(11L).name("Cold Brew").basePrice(new BigDecimal("55000")).category(coffeeCat).build();

        when(productRepository.findAvailableWithCategory()).thenReturn(List.of(p1, p2));

        List<DynamicPricingResultDto> results = dynamicPricingService.evaluateStorewidePricing();

        assertEquals(2, results.size());
        verify(productRepository, times(1)).findAvailableWithCategory();
        verify(productRepository, never()).findById(anyLong());
    }

    @Test
    void calculateDynamicPriceForProduct_shouldIncludeExactBoundaryStarts() {
        Category pastryCat = Category.builder().id(2L).slug("banh-ngot-thu-cong").name("Bánh ngọt").build();
        Product croissant = Product.builder().id(20L).name("Croissant").basePrice(new BigDecimal("40000")).category(pastryCat).build();

        DynamicPricingResultDto clearanceAtBoundary =
                dynamicPricingService.calculateDynamicPriceForProduct(croissant, LocalTime.of(20, 30));
        assertTrue(clearanceAtBoundary.isShelfLifeClearance());
        assertEquals(new BigDecimal("30000"), clearanceAtBoundary.getDynamicPrice());

        Category coffeeCat = Category.builder().id(1L).slug("ca-phe").name("Cà phê").build();
        Product latte = Product.builder().id(21L).name("Latte").basePrice(new BigDecimal("50000")).category(coffeeCat).build();

        DynamicPricingResultDto happyHourAtBoundary =
                dynamicPricingService.calculateDynamicPriceForProduct(latte, LocalTime.of(14, 0));
        assertTrue(happyHourAtBoundary.isHappyHour());
        assertEquals(new BigDecimal("44000"), happyHourAtBoundary.getDynamicPrice());
    }

    @Test
    void calculateDynamicPriceForProduct_shouldHandleNullBasePriceAndNullCategorySafely() {
        Product broken = Product.builder().id(30L).name("Mystery").basePrice(null).category(null).build();

        DynamicPricingResultDto result =
                dynamicPricingService.calculateDynamicPriceForProduct(broken, LocalTime.of(15, 0));

        assertEquals(BigDecimal.ZERO, result.getBasePrice());
        assertEquals(BigDecimal.ZERO, result.getDynamicPrice());
        assertEquals(BigDecimal.ZERO, result.getDiscountAmount());
    }
}
