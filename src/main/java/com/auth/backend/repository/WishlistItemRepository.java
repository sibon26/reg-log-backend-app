package com.auth.backend.repository;

import com.auth.backend.entity.WishlistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WishlistItemRepository extends JpaRepository<WishlistItem, Long> {

    @Query("SELECT w FROM WishlistItem w JOIN FETCH w.toy WHERE w.user.id = :userId ORDER BY w.createdAt DESC")
    List<WishlistItem> findByUserIdWithToyOrderByCreatedAtDesc(@Param("userId") Long userId);

    @Query("SELECT w.toy.id FROM WishlistItem w WHERE w.user.id = :userId ORDER BY w.createdAt DESC")
    List<Long> findToyIdsByUserId(@Param("userId") Long userId);

    Optional<WishlistItem> findByUser_IdAndToy_Id(Long userId, Long toyId);

    boolean existsByUser_IdAndToy_Id(Long userId, Long toyId);

    void deleteByUser_IdAndToy_Id(Long userId, Long toyId);
}
