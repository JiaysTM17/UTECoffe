package com.utecoffe.repository;

import com.utecoffe.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findBySlug(String slug);
    @Query("SELECT p FROM Product p LEFT JOIN FETCH p.category WHERE p.category.id = :categoryId AND p.isAvailable = true")
    List<Product> findByCategoryIdAndIsAvailableTrue(@Param("categoryId") Long categoryId);
    List<Product> findByIsFeaturedTrueAndIsAvailableTrue();
    List<Product> findByIsAvailableTrue();

    @Query("SELECT p FROM Product p LEFT JOIN FETCH p.category WHERE p.isAvailable = true")
    List<Product> findAvailableWithCategory();

    @Query("SELECT p FROM Product p WHERE p.isAvailable = true AND " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    List<Product> searchProducts(@Param("keyword") String keyword);
}
