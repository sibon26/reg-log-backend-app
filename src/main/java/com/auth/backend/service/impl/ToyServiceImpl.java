package com.auth.backend.service.impl;

import com.auth.backend.dto.ToyDTO;
import com.auth.backend.entity.Toy;
import com.auth.backend.entity.ToyCategory;
import com.auth.backend.exception.BadRequestException;
import com.auth.backend.exception.ResourceNotFoundException;
import com.auth.backend.repository.ToyRepository;
import com.auth.backend.service.ToyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ToyServiceImpl implements ToyService {

    private static final Logger log = LoggerFactory.getLogger(ToyServiceImpl.class);

    private final ToyRepository toyRepository;

    public ToyServiceImpl(ToyRepository toyRepository) {
        this.toyRepository = toyRepository;
    }

    private String normalizeAgeGroup(String ageGroup) {
        if (ageGroup == null || ageGroup.trim().isEmpty() || "all".equalsIgnoreCase(ageGroup)) {
            return null;
        }
        String trimmed = ageGroup.trim();
        if (trimmed.endsWith("yrs")) {
            return trimmed.replace("yrs", "Years");
        }
        return trimmed;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ToyDTO> getAllToys(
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
    ) {
        String cleanQuery = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        String cleanAge = normalizeAgeGroup(ageGroup);
        String cleanBrand = (brand != null && !brand.trim().isEmpty() && !"all".equalsIgnoreCase(brand)) ? brand.trim() : null;
        String cleanMaterial = (material != null && !material.trim().isEmpty() && !"all".equalsIgnoreCase(material)) ? material.trim() : null;

        List<Toy> toys = toyRepository.searchToys(
                category,
                cleanAge,
                cleanBrand,
                cleanMaterial,
                minRating,
                safetyOnly,
                inStockOnly,
                minPrice,
                maxPrice,
                cleanQuery
        );
        return toys.stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ToyDTO> getToysPaged(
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
    ) {
        String cleanQuery = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        String cleanAge = normalizeAgeGroup(ageGroup);
        String cleanBrand = (brand != null && !brand.trim().isEmpty() && !"all".equalsIgnoreCase(brand)) ? brand.trim() : null;
        String cleanMaterial = (material != null && !material.trim().isEmpty() && !"all".equalsIgnoreCase(material)) ? material.trim() : null;

        Sort sort = Sort.by(Sort.Order.desc("featured"), Sort.Order.asc("id"));
        if ("price-low".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Direction.ASC, "price");
        } else if ("price-high".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Direction.DESC, "price");
        } else if ("rating".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Order.desc("rating"), Sort.Order.desc("reviewCount"));
        } else if ("name".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Direction.ASC, "name");
        } else if ("newest".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Direction.DESC, "id");
        } else if ("discount".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Order.desc("mrp"), Sort.Order.asc("price"));
        }

        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)), sort);
        Page<Toy> result = toyRepository.searchToysPaged(
                category,
                cleanAge,
                cleanBrand,
                cleanMaterial,
                minRating,
                safetyOnly,
                inStockOnly,
                lowStockOnly,
                minPrice,
                maxPrice,
                cleanQuery,
                pageable
        );
        return result.map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public ToyDTO getToyById(Long id) {
        Toy toy = toyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Toy not found with id: " + id));
        return mapToDTO(toy);
    }

    @Override
    @Transactional
    public ToyDTO createToy(ToyDTO dto) {
        Toy toy = mapToEntity(dto);
        Toy saved = toyRepository.save(toy);
        log.info("Created new toy product: {} (ID: {})", saved.getName(), saved.getId());
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public ToyDTO updateToy(Long id, ToyDTO dto) {
        Toy toy = toyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Toy not found with id: " + id));

        toy.setName(dto.getName());
        toy.setBrand(dto.getBrand());
        toy.setCategory(dto.getCategory());
        toy.setAgeGroup(normalizeAgeGroup(dto.getAgeGroup()) != null ? normalizeAgeGroup(dto.getAgeGroup()) : dto.getAgeGroup());
        toy.setMaterial(dto.getMaterial());
        toy.setSafetyCertified(dto.isSafetyCertified());
        toy.setPrice(dto.getPrice());
        toy.setMrp(dto.getMrp());
        toy.setDiscountPrice(dto.getDiscountPrice());
        if (dto.getSafetyCertification() != null && !dto.getSafetyCertification().isBlank()) {
            toy.setSafetyCertification(dto.getSafetyCertification());
        }
        toy.setFeatured(dto.isFeatured());
        toy.setStockQuantity(dto.getStockQuantity());
        toy.setImageUrl(dto.getImageUrl());
        toy.setDescription(dto.getDescription());
        if (dto.getRating() != null) toy.setRating(dto.getRating());
        if (dto.getReviewCount() != null) toy.setReviewCount(dto.getReviewCount());

        Toy updated = toyRepository.save(toy);
        log.info("Updated toy product: ID {}", updated.getId());
        return mapToDTO(updated);
    }

    @Override
    @Transactional
    public ToyDTO updateStock(Long id, int stockQuantity) {
        if (stockQuantity < 0) {
            throw new BadRequestException("Stock quantity cannot be negative");
        }
        Toy toy = toyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Toy not found with id: " + id));
        toy.setStockQuantity(stockQuantity);
        Toy updated = toyRepository.save(toy);
        log.info("Updated stock for toy {} (ID: {}) to {}", updated.getName(), updated.getId(), stockQuantity);
        return mapToDTO(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ToyDTO> getLowStockToys(int threshold) {
        return toyRepository.findByStockQuantityLessThanOrderByStockQuantityAsc(threshold)
                .stream()
                .limit(25)
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteToy(Long id) {
        if (!toyRepository.existsById(id)) {
            throw new ResourceNotFoundException("Toy not found with id: " + id);
        }
        toyRepository.deleteById(id);
        log.info("Deleted toy product: ID {}", id);
    }

    private ToyDTO mapToDTO(Toy toy) {
        return ToyDTO.fromEntity(toy);
    }

    private Toy mapToEntity(ToyDTO dto) {
        Toy toy = Toy.builder()
                .name(dto.getName())
                .brand(dto.getBrand())
                .category(dto.getCategory())
                .ageGroup(normalizeAgeGroup(dto.getAgeGroup()) != null ? normalizeAgeGroup(dto.getAgeGroup()) : dto.getAgeGroup())
                .material(dto.getMaterial())
                .safetyCertified(dto.isSafetyCertified())
                .price(dto.getPrice())
                .mrp(dto.getMrp())
                .stockQuantity(dto.getStockQuantity())
                .imageUrl(dto.getImageUrl())
                .description(dto.getDescription())
                .rating(dto.getRating() != null ? dto.getRating() : 4.8)
                .reviewCount(dto.getReviewCount() != null ? dto.getReviewCount() : 120)
                .build();
        toy.setDiscountPrice(dto.getDiscountPrice());
        toy.setSafetyCertification(
                dto.getSafetyCertification() != null && !dto.getSafetyCertification().isBlank()
                        ? dto.getSafetyCertification()
                        : "BIS IS-9873 / ASTM F963"
        );
        toy.setFeatured(dto.isFeatured());
        return toy;
    }
}
