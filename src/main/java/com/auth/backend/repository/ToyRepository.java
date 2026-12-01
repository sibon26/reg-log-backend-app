package com.auth.backend.repository;

import com.auth.backend.entity.Toy;
import com.auth.backend.entity.ToyCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ToyRepository extends JpaRepository<Toy, Long> {

    List<Toy> findByCategory(ToyCategory category);

    long countByCategory(ToyCategory category);

    List<Toy> findByAgeGroup(String ageGroup);

    List<Toy> findByPriceBetween(BigDecimal minPrice, BigDecimal maxPrice);

    List<Toy> findByStockQuantityLessThanOrderByStockQuantityAsc(int threshold);

    long countByStockQuantityLessThan(int threshold);

    @Query("SELECT t FROM Toy t WHERE " +
           "(:category IS NULL OR t.category = :category) AND " +
           "(:ageGroup IS NULL OR :ageGroup = '' OR t.ageGroup = :ageGroup) AND " +
           "(:brand IS NULL OR :brand = '' OR LOWER(t.brand) LIKE LOWER(CONCAT('%', :brand, '%'))) AND " +
           "(:material IS NULL OR :material = '' OR LOWER(t.material) LIKE LOWER(CONCAT('%', :material, '%'))) AND " +
           "(:minRating IS NULL OR t.rating >= :minRating) AND " +
           "(:safetyOnly IS NULL OR :safetyOnly = false OR t.safetyCertified = true) AND " +
           "(:inStockOnly IS NULL OR :inStockOnly = false OR t.stockQuantity > 0) AND " +
           "(:minPrice IS NULL OR t.price >= :minPrice) AND " +
           "(:maxPrice IS NULL OR t.price <= :maxPrice) AND " +
           "(:query IS NULL OR :query = '' OR " +
           " LOWER(t.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           " LOWER(t.brand) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           " LOWER(t.description) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<Toy> searchToys(
            @Param("category") ToyCategory category,
            @Param("ageGroup") String ageGroup,
            @Param("brand") String brand,
            @Param("material") String material,
            @Param("minRating") Double minRating,
            @Param("safetyOnly") Boolean safetyOnly,
            @Param("inStockOnly") Boolean inStockOnly,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("query") String query
    );

    @Query("SELECT t FROM Toy t WHERE " +
           "(:category IS NULL OR t.category = :category) AND " +
           "(:ageGroup IS NULL OR :ageGroup = '' OR t.ageGroup = :ageGroup) AND " +
           "(:brand IS NULL OR :brand = '' OR LOWER(t.brand) LIKE LOWER(CONCAT('%', :brand, '%'))) AND " +
           "(:material IS NULL OR :material = '' OR LOWER(t.material) LIKE LOWER(CONCAT('%', :material, '%'))) AND " +
           "(:minRating IS NULL OR t.rating >= :minRating) AND " +
           "(:safetyOnly IS NULL OR :safetyOnly = false OR t.safetyCertified = true) AND " +
           "(:inStockOnly IS NULL OR :inStockOnly = false OR t.stockQuantity > 0) AND " +
           "(:lowStockOnly IS NULL OR :lowStockOnly = false OR t.stockQuantity < 10) AND " +
           "(:minPrice IS NULL OR t.price >= :minPrice) AND " +
           "(:maxPrice IS NULL OR t.price <= :maxPrice) AND " +
           "(:query IS NULL OR :query = '' OR " +
           " LOWER(t.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           " LOWER(t.brand) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           " LOWER(t.description) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Toy> searchToysPaged(
            @Param("category") ToyCategory category,
            @Param("ageGroup") String ageGroup,
            @Param("brand") String brand,
            @Param("material") String material,
            @Param("minRating") Double minRating,
            @Param("safetyOnly") Boolean safetyOnly,
            @Param("inStockOnly") Boolean inStockOnly,
            @Param("lowStockOnly") Boolean lowStockOnly,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("query") String query,
            Pageable pageable
    );
}
