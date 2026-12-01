package com.auth.backend.controller;

import com.auth.backend.dto.*;
import com.auth.backend.service.CategoryService;
import com.auth.backend.service.CouponService;
import com.auth.backend.service.OrderService;
import com.auth.backend.service.ReviewService;
import com.auth.backend.service.StockAlertService;
import com.auth.backend.service.WishlistService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class StorefrontExtrasController {

    private final OrderService orderService;
    private final CategoryService categoryService;
    private final CouponService couponService;
    private final ReviewService reviewService;
    private final WishlistService wishlistService;
    private final StockAlertService stockAlertService;

    public StorefrontExtrasController(OrderService orderService,
                                      CategoryService categoryService,
                                      CouponService couponService,
                                      ReviewService reviewService,
                                      WishlistService wishlistService,
                                      StockAlertService stockAlertService) {
        this.orderService = orderService;
        this.categoryService = categoryService;
        this.couponService = couponService;
        this.reviewService = reviewService;
        this.wishlistService = wishlistService;
        this.stockAlertService = stockAlertService;
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse> getActiveCategories() {
        return ResponseEntity.ok(ApiResponse.success("Active categories retrieved", categoryService.getActiveCategories()));
    }

    @GetMapping("/coupons/validate")
    public ResponseEntity<ApiResponse> validateCoupon(
            @RequestParam String code,
            @RequestParam(required = false) BigDecimal amount
    ) {
        CouponDTO valid = couponService.validateCoupon(code, amount);
        return ResponseEntity.ok(ApiResponse.success("Promo code applied!", valid));
    }

    @PostMapping("/orders")
    public ResponseEntity<ApiResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        OrderDTO created = orderService.createOrder(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Order placed successfully", created));
    }

    @GetMapping("/orders/my")
    public ResponseEntity<ApiResponse> getMyOrders(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success("Orders retrieved", orderService.getMyOrders(userDetails.getUsername())));
    }

    @PutMapping("/orders/{id}/cancel")
    public ResponseEntity<ApiResponse> cancelMyOrder(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        OrderDTO cancelled = orderService.cancelMyOrder(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Order cancelled and stock restored", cancelled));
    }

    @GetMapping("/products/{productId}/reviews")
    public ResponseEntity<ApiResponse> getProductReviews(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "8") int size
    ) {
        return ResponseEntity.ok(ApiResponse.success("Product reviews retrieved", reviewService.getProductReviews(productId, page, size)));
    }

    @GetMapping("/products/{productId}/can-review")
    public ResponseEntity<ApiResponse> canReviewProduct(
            @PathVariable Long productId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        boolean eligible = userDetails != null && reviewService.canUserReview(productId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Eligibility checked", Map.of("canReview", eligible)));
    }

    @PostMapping("/products/{productId}/reviews")
    public ResponseEntity<ApiResponse> addProductReview(
            @PathVariable Long productId,
            @Valid @RequestBody ReviewDTO dto,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        ReviewDTO created = reviewService.addOrUpdateVerifiedReview(productId, dto, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Thank you for your verified review!", created));
    }

    @GetMapping("/wishlist")
    public ResponseEntity<ApiResponse> getMyWishlist(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success("Wishlist retrieved", wishlistService.getMyWishlist(userDetails.getUsername())));
    }

    @GetMapping("/wishlist/ids")
    public ResponseEntity<ApiResponse> getMyWishlistIds(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success("Wishlist IDs retrieved", wishlistService.getMyWishlistIds(userDetails.getUsername())));
    }

    @PostMapping("/wishlist/{toyId}/toggle")
    public ResponseEntity<ApiResponse> toggleWishlist(
            @PathVariable Long toyId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Map<String, Object> result = wishlistService.toggleWishlist(toyId, userDetails.getUsername());
        boolean added = Boolean.TRUE.equals(result.get("wishlisted"));
        return ResponseEntity.ok(ApiResponse.success(
                added ? "Saved to your wishlist" : "Removed from your wishlist",
                result
        ));
    }

    @DeleteMapping("/wishlist/{toyId}")
    public ResponseEntity<ApiResponse> removeFromWishlist(
            @PathVariable Long toyId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Removed from wishlist",
                wishlistService.removeFromWishlist(toyId, userDetails.getUsername())
        ));
    }

    @PostMapping("/wishlist/sync")
    public ResponseEntity<ApiResponse> syncWishlist(
            @RequestBody(required = false) List<Long> toyIds,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Wishlist synced with database",
                wishlistService.syncWishlist(toyIds, userDetails.getUsername())
        ));
    }

    @GetMapping("/stock-alerts/my")
    public ResponseEntity<ApiResponse> getMyStockAlerts(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success("Stock alerts retrieved", stockAlertService.getMyAlerts(userDetails.getUsername())));
    }

    @GetMapping("/stock-alerts/ids")
    public ResponseEntity<ApiResponse> getMyStockAlertIds(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success("Stock alert IDs retrieved", stockAlertService.getMyAlertToyIds(userDetails.getUsername())));
    }

    @PostMapping("/stock-alerts/{toyId}/toggle")
    public ResponseEntity<ApiResponse> toggleStockAlert(
            @PathVariable Long toyId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Map<String, Object> result = stockAlertService.toggleAlert(toyId, userDetails.getUsername());
        boolean subscribed = Boolean.TRUE.equals(result.get("subscribed"));
        return ResponseEntity.ok(ApiResponse.success(
                subscribed ? "Restock alert enabled! We will notify you when it's back." : "Restock alert removed",
                result
        ));
    }
}
