package com.utecoffe.service.impl;

import com.utecoffe.dto.response.MenuEngineeringReportDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.Product;
import com.utecoffe.entity.Recipe;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.repository.RecipeRepository;
import com.utecoffe.repository.ReviewRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MenuEngineeringServiceImplTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private RecipeRepository recipeRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private ReviewRepository reviewRepository;

    @InjectMocks
    private MenuEngineeringServiceImpl menuEngineeringService;

    @Test
    void analyzeMenuPortfolio_shouldBatchLoadRecipesAndHandleZeroBasePriceSafely() {
        Product p1 = Product.builder().id(1L).name("Espresso").slug("espresso")
                .basePrice(new BigDecimal("50000")).isAvailable(true).build();
        Product p2 = Product.builder().id(2L).name("Gift Sample").slug("gift")
                .basePrice(BigDecimal.ZERO).isAvailable(true).build();

        Ingredient bean = Ingredient.builder().id(10L).currentCostPrice(new BigDecimal("500")).build();
        Recipe r1 = Recipe.builder().product(p1).ingredient(bean).quantityRequired(new BigDecimal("20")).build();
        Recipe r2 = Recipe.builder().product(p2).ingredient(bean).quantityRequired(new BigDecimal("10")).build();

        when(productRepository.findByIsAvailableTrue()).thenReturn(List.of(p1, p2));
        when(recipeRepository.findByProductIdIn(List.of(1L, 2L))).thenReturn(List.of(r1, r2));
        when(orderItemRepository.findAll()).thenReturn(List.of());
        when(reviewRepository.findAll()).thenReturn(List.of());

        MenuEngineeringReportDto report = menuEngineeringService.analyzeMenuPortfolio(1L);

        assertEquals(2, report.getTotalMenuItemsAnalyzed());
        verify(recipeRepository, times(1)).findByProductIdIn(anyList());
        verify(recipeRepository, never()).findByProductId(anyLong());
    }
}
