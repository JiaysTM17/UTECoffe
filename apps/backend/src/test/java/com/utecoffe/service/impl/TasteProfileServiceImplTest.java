package com.utecoffe.service.impl;

import com.utecoffe.dto.response.TasteMatchResultDto;
import com.utecoffe.entity.Category;
import com.utecoffe.entity.Product;
import com.utecoffe.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TasteProfileServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private TasteProfileServiceImpl tasteProfileService;

    @Test
    void matchPalate_shouldUseFindAvailableWithCategoryAndFilterUnavailableProducts() {
        Category cat = Category.builder().id(1L).name("Cà phê").build();
        Product available = Product.builder().id(1L).slug("espresso-signature-utecoffe").name("Espresso")
                .category(cat).isAvailable(true).build();
        Product unavailable = Product.builder().id(2L).slug("cold-brew-cam-vang-specialty").name("Cold Brew")
                .category(cat).isAvailable(false).build();

        when(productRepository.findAvailableWithCategory()).thenReturn(List.of(available, unavailable));

        List<TasteMatchResultDto> results = tasteProfileService.matchPalate(2.0, 4.8, 3.2, 4.6, 4.2, 10);

        assertEquals(1, results.size());
        assertEquals("espresso-signature-utecoffe", results.get(0).getProductSlug());
        verify(productRepository, never()).findAll();
    }

    @Test
    void matchPalate_shouldSanitizeNanAndInfinityInputs() {
        Product available = Product.builder().id(1L).slug("espresso-signature-utecoffe").name("Espresso")
                .isAvailable(true).build();
        when(productRepository.findAvailableWithCategory()).thenReturn(List.of(available));

        List<TasteMatchResultDto> results = tasteProfileService.matchPalate(
                Double.NaN, Double.POSITIVE_INFINITY, -5.0, 10.0, 3.0, 5);

        assertEquals(1, results.size());
        assertTrue(Double.isFinite(results.get(0).getMatchScorePercent()));
        assertTrue(Double.isFinite(results.get(0).getCosineSimilarity()));
    }
}
