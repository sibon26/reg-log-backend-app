package com.auth.backend.service;

import com.auth.backend.dto.ToyDTO;
import com.auth.backend.entity.ToyCategory;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.util.List;

public interface ToyService {

    List<ToyDTO> getAllToys(
            ToyCategory category,
            String ageGroup,
            String brand,
            String material,
            Double minRating,
            Boolean safetyOnly,
            Boolean inStockOnly,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String search
    );

    Page<ToyDTO> getToysPaged(
            ToyCategory category,
            String ageGroup,
            String brand,
            String material,
            Double minRating,
            Boolean safetyOnly,
            Boolean inStockOnly,
            Boolean lowStockOnly,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String search,
            String sortBy,
            int page,
            int size
    );

    ToyDTO getToyById(Long id);

    ToyDTO createToy(ToyDTO toyDTO);

    ToyDTO updateToy(Long id, ToyDTO toyDTO);

    ToyDTO updateStock(Long id, int stockQuantity);

    List<ToyDTO> getLowStockToys(int threshold);

    void deleteToy(Long id);
}
