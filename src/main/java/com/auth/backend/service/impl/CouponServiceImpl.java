package com.auth.backend.service.impl;

import com.auth.backend.dto.CouponDTO;
import com.auth.backend.entity.Coupon;
import com.auth.backend.exception.BadRequestException;
import com.auth.backend.exception.ResourceNotFoundException;
import com.auth.backend.repository.CouponRepository;
import com.auth.backend.service.CouponService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CouponServiceImpl implements CouponService {

    private static final Logger log = LoggerFactory.getLogger(CouponServiceImpl.class);

    private final CouponRepository couponRepository;

    public CouponServiceImpl(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CouponDTO> getAllCoupons() {
        return couponRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public CouponDTO createCoupon(CouponDTO dto) {
        String code = dto.getCode().trim().toUpperCase();
        if (couponRepository.existsByCodeIgnoreCase(code)) {
            throw new BadRequestException("Coupon code already exists: " + code);
        }

        Coupon coupon = new Coupon();
        coupon.setCode(code);
        coupon.setDiscountType(dto.getDiscountType());
        coupon.setDiscountValue(dto.getDiscountValue());
        coupon.setMinOrderAmount(dto.getMinOrderAmount() != null ? dto.getMinOrderAmount() : BigDecimal.ZERO);
        coupon.setExpiryDate(dto.getExpiryDate());
        coupon.setUsageLimit(dto.getUsageLimit() != null ? dto.getUsageLimit() : 100);
        coupon.setUsedCount(0);
        coupon.setActive(dto.isActive());

        Coupon saved = couponRepository.save(coupon);
        log.info("Created promo coupon: {}", saved.getCode());
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public CouponDTO updateCoupon(Long id, CouponDTO dto) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found with id: " + id));

        String code = dto.getCode().trim().toUpperCase();
        if (!coupon.getCode().equalsIgnoreCase(code) && couponRepository.existsByCodeIgnoreCase(code)) {
            throw new BadRequestException("Coupon code already exists: " + code);
        }

        coupon.setCode(code);
        coupon.setDiscountType(dto.getDiscountType());
        coupon.setDiscountValue(dto.getDiscountValue());
        coupon.setMinOrderAmount(dto.getMinOrderAmount() != null ? dto.getMinOrderAmount() : BigDecimal.ZERO);
        coupon.setExpiryDate(dto.getExpiryDate());
        if (dto.getUsageLimit() != null) coupon.setUsageLimit(dto.getUsageLimit());
        coupon.setActive(dto.isActive());

        Coupon updated = couponRepository.save(coupon);
        return mapToDTO(updated);
    }

    @Override
    @Transactional
    public CouponDTO toggleCouponStatus(Long id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found with id: " + id));
        coupon.setActive(!coupon.isActive());
        return mapToDTO(couponRepository.save(coupon));
    }

    @Override
    @Transactional
    public void deleteCoupon(Long id) {
        if (!couponRepository.existsById(id)) {
            throw new ResourceNotFoundException("Coupon not found with id: " + id);
        }
        couponRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public CouponDTO validateCoupon(String code, BigDecimal orderAmount) {
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new BadRequestException("Invalid promo code: " + code));

        if (!coupon.isActive()) {
            throw new BadRequestException("This promo code is currently inactive");
        }
        if (coupon.getExpiryDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("This promo code expired on " + coupon.getExpiryDate());
        }
        if (coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new BadRequestException("This promo code has reached its usage limit");
        }
        if (orderAmount != null && coupon.getMinOrderAmount() != null
                && orderAmount.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new BadRequestException("Minimum order of ₹" + coupon.getMinOrderAmount() + " required for " + coupon.getCode());
        }

        return mapToDTO(coupon);
    }

    private CouponDTO mapToDTO(Coupon c) {
        CouponDTO dto = new CouponDTO();
        dto.setId(c.getId());
        dto.setCode(c.getCode());
        dto.setDiscountType(c.getDiscountType());
        dto.setDiscountValue(c.getDiscountValue());
        dto.setMinOrderAmount(c.getMinOrderAmount());
        dto.setExpiryDate(c.getExpiryDate());
        dto.setUsageLimit(c.getUsageLimit());
        dto.setUsedCount(c.getUsedCount());
        dto.setActive(c.isActive());
        dto.setExpired(c.getExpiryDate().isBefore(LocalDate.now()));
        dto.setCreatedAt(c.getCreatedAt());
        return dto;
    }
}
