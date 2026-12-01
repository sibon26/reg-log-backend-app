package com.auth.backend.controller;

import com.auth.backend.dto.ApiResponse;
import com.auth.backend.dto.CouponDTO;
import com.auth.backend.service.CouponService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/coupons")
public class AdminCouponController {

    private final CouponService couponService;

    public AdminCouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getAllCoupons() {
        return ResponseEntity.ok(ApiResponse.success("Coupons retrieved", couponService.getAllCoupons()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse> createCoupon(@Valid @RequestBody CouponDTO dto) {
        CouponDTO created = couponService.createCoupon(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Coupon created successfully", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updateCoupon(@PathVariable Long id, @Valid @RequestBody CouponDTO dto) {
        return ResponseEntity.ok(ApiResponse.success("Coupon updated successfully", couponService.updateCoupon(id, dto)));
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<ApiResponse> toggleCouponStatus(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Coupon status updated", couponService.toggleCouponStatus(id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteCoupon(@PathVariable Long id) {
        couponService.deleteCoupon(id);
        return ResponseEntity.ok(ApiResponse.success("Coupon deleted successfully"));
    }
}
