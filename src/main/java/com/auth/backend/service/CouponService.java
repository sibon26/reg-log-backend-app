package com.auth.backend.service;

import com.auth.backend.dto.CouponDTO;
import java.math.BigDecimal;
import java.util.List;

public interface CouponService {
    List<CouponDTO> getAllCoupons();
    CouponDTO createCoupon(CouponDTO dto);
    CouponDTO updateCoupon(Long id, CouponDTO dto);
    CouponDTO toggleCouponStatus(Long id);
    void deleteCoupon(Long id);
    CouponDTO validateCoupon(String code, BigDecimal orderAmount);
}
