package com.auth.backend.repository;

import com.auth.backend.entity.StockAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StockAlertRepository extends JpaRepository<StockAlert, Long> {

    @Query("SELECT s FROM StockAlert s JOIN FETCH s.toy WHERE s.user.id = :userId ORDER BY s.createdAt DESC")
    List<StockAlert> findByUserIdWithToyOrderByCreatedAtDesc(@Param("userId") Long userId);

    @Query("SELECT s.toy.id FROM StockAlert s WHERE s.user.id = :userId ORDER BY s.createdAt DESC")
    List<Long> findToyIdsByUserId(@Param("userId") Long userId);

    Optional<StockAlert> findByUser_IdAndToy_Id(Long userId, Long toyId);
}
