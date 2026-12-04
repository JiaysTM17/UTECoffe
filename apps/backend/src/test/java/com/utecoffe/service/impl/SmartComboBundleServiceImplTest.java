package com.utecoffe.service.impl;

import com.utecoffe.dto.response.SmartComboBundleDto;
import com.utecoffe.entity.Category;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.Product;
import com.utecoffe.entity.Recipe;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.repository.RecipeRepository;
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
class SmartComboBundleServiceImplTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private RecipeRepository recipeRepository;

    @InjectMocks
    private SmartComboBundleServiceImpl smartComboBundleService;

    @Test
    void synthesizeParetoCombos_shouldBatchLoadRecipesAndCategoriesWithoutNestedQueries() {
        Category bevCat = Category.builder().id(1L).slug("ca-phe").name("Cà phê").build();
        Category pasCat = Category.builder().id(2L).slug("banh-ngot").name("Bánh ngọt").build();

        Product b1 = Product.builder().id(1L).name("Pour Over Geisha").category(bevCat)
                .basePrice(new BigDecimal("95000")).isAvailable(true).build();
        Product b2 = Product.builder().id(2L).name("Espresso").category(bevCat)
                .basePrice(new BigDecimal("45000")).isAvailable(true).build();
        Product p1 = Product.builder().id(3L).name("Croissant Bơ").category(pasCat)
                .basePrice(new BigDecimal("45000")).isAvailable(true).build();
        Product p2 = Product.builder().id(4L).name("Basque Cheesecake").category(pasCat)
                .basePrice(BigDecimal.ZERO).isAvailable(true).build();

        Ingredient bean = Ingredient.builder().id(10L).currentCostPrice(new BigDecimal("1000")).build();
        when(productRepository.findAvailableWithCategory()).thenReturn(List.of(b1, b2, p1, p2));
        when(recipeRepository.findByProductIdIn(List.of(1L, 2L, 3L, 4L))).thenReturn(List.of(
                Recipe.builder().product(b1).ingredient(bean).quantityRequired(new BigDecimal("20")).build(),
                Recipe.builder().product(b2).ingredient(bean).quantityRequired(new BigDecimal("12")).build(),
                Recipe.builder().product(p1).ingredient(bean).quantityRequired(new BigDecimal("15")).build(),
                Recipe.builder().product(p2).ingredient(bean).quantityRequired(new BigDecimal("14")).build()
        ));

        SmartComboBundleDto dto = smartComboBundleService.synthesizeParetoCombos(5);

        assertEquals(4, dto.getTotalCandidatePairsEvaluated());
        assertFalse(dto.getRecommendedBundles().isEmpty());
        verify(recipeRepository, times(1)).findByProductIdIn(anyList());
        verify(recipeRepository, never()).findByProductId(anyLong());
        verify(productRepository, never()).findByIsAvailableTrue();
    }
}
