package com.auth.backend.service.impl;

import com.auth.backend.dto.CategoryDTO;
import com.auth.backend.entity.Category;
import com.auth.backend.entity.ToyCategory;
import com.auth.backend.exception.BadRequestException;
import com.auth.backend.exception.ResourceNotFoundException;
import com.auth.backend.repository.CategoryRepository;
import com.auth.backend.repository.ToyRepository;
import com.auth.backend.service.CategoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CategoryServiceImpl implements CategoryService {

    private static final Logger log = LoggerFactory.getLogger(CategoryServiceImpl.class);

    private final CategoryRepository categoryRepository;
    private final ToyRepository toyRepository;

    public CategoryServiceImpl(CategoryRepository categoryRepository, ToyRepository toyRepository) {
        this.categoryRepository = categoryRepository;
        this.toyRepository = toyRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDTO> getAllCategories() {
        return categoryRepository.findAllByOrderByIdAsc()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDTO> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByIdAsc()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public CategoryDTO createCategory(CategoryDTO dto) {
        String normalizedCode = dto.getCode().trim().toUpperCase().replace(" ", "_");
        if (categoryRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new BadRequestException("Category code already exists: " + normalizedCode);
        }

        Category category = new Category(
                normalizedCode,
                dto.getName().trim(),
                dto.getDescription(),
                dto.getIcon(),
                dto.isActive()
        );
        Category saved = categoryRepository.save(category);
        log.info("Created toy category: {} ({})", saved.getName(), saved.getCode());
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public CategoryDTO updateCategory(Long id, CategoryDTO dto) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        String normalizedCode = dto.getCode().trim().toUpperCase().replace(" ", "_");
        if (!category.getCode().equalsIgnoreCase(normalizedCode)
                && categoryRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new BadRequestException("Category code already exists: " + normalizedCode);
        }

        category.setCode(normalizedCode);
        category.setName(dto.getName().trim());
        category.setDescription(dto.getDescription());
        if (dto.getIcon() != null && !dto.getIcon().isBlank()) {
            category.setIcon(dto.getIcon().trim());
        }
        category.setActive(dto.isActive());

        Category updated = categoryRepository.save(category);
        log.info("Updated category ID {}: {}", updated.getId(), updated.getName());
        return mapToDTO(updated);
    }

    @Override
    @Transactional
    public CategoryDTO toggleStatus(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
        category.setActive(!category.isActive());
        Category updated = categoryRepository.save(category);
        log.info("Toggled category {} active status to {}", updated.getCode(), updated.isActive());
        return mapToDTO(updated);
    }

    @Override
    @Transactional
    public void deleteCategory(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new ResourceNotFoundException("Category not found with id: " + id);
        }
        categoryRepository.deleteById(id);
        log.info("Deleted category ID {}", id);
    }

    private CategoryDTO mapToDTO(Category cat) {
        CategoryDTO dto = new CategoryDTO();
        dto.setId(cat.getId());
        dto.setCode(cat.getCode());
        dto.setName(cat.getName());
        dto.setDescription(cat.getDescription());
        dto.setIcon(cat.getIcon());
        dto.setActive(cat.isActive());
        dto.setCreatedAt(cat.getCreatedAt());
        dto.setUpdatedAt(cat.getUpdatedAt());

        try {
            ToyCategory enumCat = ToyCategory.valueOf(cat.getCode().toUpperCase());
            dto.setProductCount(toyRepository.countByCategory(enumCat));
        } catch (IllegalArgumentException e) {
            dto.setProductCount(0);
        }

        return dto;
    }
}
