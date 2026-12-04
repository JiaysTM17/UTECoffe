package com.utecoffe.service.impl;

import com.utecoffe.entity.Product;
import com.utecoffe.repository.CategoryRepository;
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
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    void getProductById_andGetProductsByCategory_shouldRejectInvalidIds() {
        assertThrows(IllegalArgumentException.class, () -> productService.getProductById(null));
        assertThrows(IllegalArgumentException.class, () -> productService.getProductById(0L));
        assertTrue(productService.getProductsByCategory(null).isEmpty());
        assertTrue(productService.getProductsByCategory(-1L).isEmpty());
        verify(productRepository, never()).findById(any());
        verify(productRepository, never()).findByCategoryIdAndIsAvailableTrue(any());
    }

    @Test
    void search_shouldNotMatchAllProductsWhenQueryReducesToEmptyUnaccentedText() {
        Product p1 = Product.builder().id(1L).name("Espresso").build();
        when(productRepository.searchProducts(anyString())).thenReturn(null);
        when(productRepository.findByIsAvailableTrue()).thenReturn(List.of(p1));

        // Combining diacritical mark only -> unaccented string is ""
        List<Product> results = productService.search("\u0301");
        assertTrue(results.isEmpty());
    }

    @Test
    void computeSimilarity_andLevenshtein_shouldHandleNullsSafely() {
        assertEquals(0.0, ProductServiceImpl.computeSimilarity(null, "abc"));
        assertEquals(0.0, ProductServiceImpl.computeSimilarity("abc", null));
        assertEquals(3, ProductServiceImpl.levenshteinDistance(null, "abc"));
        assertEquals(0, ProductServiceImpl.levenshteinDistance(null, null));
    }
}
