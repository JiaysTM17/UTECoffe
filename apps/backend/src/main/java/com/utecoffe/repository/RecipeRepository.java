package com.utecoffe.repository;

import com.utecoffe.entity.Recipe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecipeRepository extends JpaRepository<Recipe, Long> {
    List<Recipe> findByProductId(Long productId);
    List<Recipe> findByProductIdAndProductSizeId(Long productId, Long productSizeId);

    @Query("SELECT r FROM Recipe r LEFT JOIN FETCH r.ingredient WHERE r.product.id IN :productIds")
    List<Recipe> findByProductIdIn(@Param("productIds") List<Long> productIds);
}
