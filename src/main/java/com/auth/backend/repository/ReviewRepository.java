package com.auth.backend.repository;

import com.auth.backend.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    Page<Review> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<Review> findByToy_IdOrderByCreatedAtDesc(Long toyId, Pageable pageable);
    List<Review> findByToy_IdOrderByCreatedAtDesc(Long toyId);
    Optional<Review> findByToy_IdAndUser_Id(Long toyId, Long userId);
}
