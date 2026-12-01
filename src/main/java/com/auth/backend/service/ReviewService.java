package com.auth.backend.service;

import com.auth.backend.dto.ProductReviewsResponseDTO;
import com.auth.backend.dto.ReviewDTO;
import org.springframework.data.domain.Page;

public interface ReviewService {
    Page<ReviewDTO> getAllReviewsPaged(int page, int size);
    ProductReviewsResponseDTO getProductReviews(Long toyId, int page, int size);
    boolean canUserReview(Long toyId, String userEmail);
    ReviewDTO addOrUpdateVerifiedReview(Long toyId, ReviewDTO dto, String userEmail);
    void deleteReview(Long id);
}
