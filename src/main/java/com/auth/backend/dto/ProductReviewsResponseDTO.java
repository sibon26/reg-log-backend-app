package com.auth.backend.dto;

import org.springframework.data.domain.Page;
import java.util.Map;

public class ProductReviewsResponseDTO {
    private Long toyId;
    private Double averageRating;
    private Integer reviewCount;
    private Map<Integer, Long> ratingBreakdown;
    private Page<ReviewDTO> reviews;

    public Long getToyId() { return toyId; }
    public void setToyId(Long toyId) { this.toyId = toyId; }

    public Double getAverageRating() { return averageRating; }
    public void setAverageRating(Double averageRating) { this.averageRating = averageRating; }

    public Integer getReviewCount() { return reviewCount; }
    public void setReviewCount(Integer reviewCount) { this.reviewCount = reviewCount; }

    public Map<Integer, Long> getRatingBreakdown() { return ratingBreakdown; }
    public void setRatingBreakdown(Map<Integer, Long> ratingBreakdown) { this.ratingBreakdown = ratingBreakdown; }

    public Page<ReviewDTO> getReviews() { return reviews; }
    public void setReviews(Page<ReviewDTO> reviews) { this.reviews = reviews; }
}
