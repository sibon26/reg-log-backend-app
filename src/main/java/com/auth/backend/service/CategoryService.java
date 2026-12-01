package com.auth.backend.service;

import com.auth.backend.dto.CategoryDTO;
import java.util.List;

public interface CategoryService {
    List<CategoryDTO> getAllCategories();
    List<CategoryDTO> getActiveCategories();
    CategoryDTO createCategory(CategoryDTO dto);
    CategoryDTO updateCategory(Long id, CategoryDTO dto);
    CategoryDTO toggleStatus(Long id);
    void deleteCategory(Long id);
}
