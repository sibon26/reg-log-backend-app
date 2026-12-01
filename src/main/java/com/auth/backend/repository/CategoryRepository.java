package com.auth.backend.repository;

import com.auth.backend.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<Category> findAllByOrderByIdAsc();
    List<Category> findByActiveTrueOrderByIdAsc();
}
