package com.auth.backend.service.impl;

import com.auth.backend.dto.ProductReviewsResponseDTO;
import com.auth.backend.dto.ReviewDTO;
import com.auth.backend.entity.Review;
import com.auth.backend.entity.Toy;
import com.auth.backend.entity.User;
import com.auth.backend.exception.BadRequestException;
import com.auth.backend.exception.ResourceNotFoundException;
import com.auth.backend.repository.OrderRepository;
import com.auth.backend.repository.ReviewRepository;
import com.auth.backend.repository.ToyRepository;
import com.auth.backend.repository.UserRepository;
import com.auth.backend.service.ReviewService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReviewServiceImpl implements ReviewService {

    private static final Logger log = LoggerFactory.getLogger(ReviewServiceImpl.class);

    private final ReviewRepository reviewRepository;
    private final ToyRepository toyRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public ReviewServiceImpl(ReviewRepository reviewRepository,
                             ToyRepository toyRepository,
                             UserRepository userRepository,
                             OrderRepository orderRepository) {
        this.reviewRepository = reviewRepository;
        this.toyRepository = toyRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewDTO> getAllReviewsPaged(int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)));
        return reviewRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductReviewsResponseDTO getProductReviews(Long toyId, int page, int size) {
        Toy toy = toyRepository.findById(toyId)
                .orElseThrow(() -> new ResourceNotFoundException("Toy not found with id: " + toyId));

        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        Page<ReviewDTO> paged = reviewRepository.findByToy_IdOrderByCreatedAtDesc(toyId, pageable).map(this::mapToDTO);

        List<Review> allForToy = reviewRepository.findByToy_IdOrderByCreatedAtDesc(toyId);
        Map<Integer, Long> breakdown = new LinkedHashMap<>();
        for (int s = 5; s >= 1; s--) {
            final int star = s;
            breakdown.put(star, allForToy.stream().filter(r -> r.getRating() != null && r.getRating() == star).count());
        }

        ProductReviewsResponseDTO response = new ProductReviewsResponseDTO();
        response.setToyId(toyId);
        response.setAverageRating(toy.getRating());
        response.setReviewCount(toy.getReviewCount());
        response.setRatingBreakdown(breakdown);
        response.setReviews(paged);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canUserReview(Long toyId, String userEmail) {
        if (userEmail == null || userEmail.isBlank()) return false;
        User user = userRepository.findByEmail(userEmail).orElse(null);
        if (user == null) return false;
        return orderRepository.hasVerifiedPurchase(user.getId(), toyId);
    }

    @Override
    @Transactional
    public ReviewDTO addOrUpdateVerifiedReview(Long toyId, ReviewDTO dto, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Toy toy = toyRepository.findById(toyId)
                .orElseThrow(() -> new ResourceNotFoundException("Toy not found with id: " + toyId));

        boolean purchased = orderRepository.hasVerifiedPurchase(user.getId(), toyId);
        if (!purchased) {
            throw new BadRequestException("Only verified buyers who purchased this toy can submit a review.");
        }

        Review review = reviewRepository.findByToy_IdAndUser_Id(toyId, user.getId())
                .orElseGet(() -> {
                    Review r = new Review();
                    r.setToy(toy);
                    r.setUser(user);
                    r.setVerifiedPurchase(true);
                    return r;
                });

        review.setRating(dto.getRating());
        review.setTitle(dto.getTitle() != null && !dto.getTitle().isBlank() ? dto.getTitle().trim() : "Verified Buyer Review");
        review.setComment(dto.getComment().trim());
        review.setVerifiedPurchase(true);

        Review saved = reviewRepository.save(review);
        recalculateToyRating(toy);
        log.info("Verified review saved for toy {} by user {}", toy.getId(), user.getEmail());
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public void deleteReview(Long id) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + id));
        Long toyId = review.getToyId();
        reviewRepository.delete(review);
        if (toyId != null) {
            toyRepository.findById(toyId).ifPresent(this::recalculateToyRating);
        }
        log.info("Deleted review ID {} by admin moderation", id);
    }

    private void recalculateToyRating(Toy toy) {
        List<Review> toyReviews = reviewRepository.findByToy_IdOrderByCreatedAtDesc(toy.getId());
        if (!toyReviews.isEmpty()) {
            double avg = toyReviews.stream().mapToInt(Review::getRating).average().orElse(4.8);
            toy.setRating(Math.round(avg * 10.0) / 10.0);
            toy.setReviewCount(toyReviews.size());
        } else {
            toy.setRating(4.8);
            toy.setReviewCount(0);
        }
        toyRepository.save(toy);
    }

    private ReviewDTO mapToDTO(Review r) {
        ReviewDTO dto = new ReviewDTO();
        dto.setId(r.getId());
        dto.setToyId(r.getToyId());
        dto.setToyName(r.getToyName());
        dto.setUserId(r.getUserId());
        dto.setCustomerName(r.getCustomerName());
        dto.setRating(r.getRating());
        dto.setTitle(r.getTitle());
        dto.setComment(r.getComment());
        dto.setVerifiedPurchase(r.isVerifiedPurchase());
        dto.setCreatedAt(r.getCreatedAt());
        dto.setUpdatedAt(r.getUpdatedAt());
        return dto;
    }
}
