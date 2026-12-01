package com.auth.backend.service.impl;

import com.auth.backend.dto.CouponDTO;
import com.auth.backend.dto.CreateOrderRequest;
import com.auth.backend.dto.OrderDTO;
import com.auth.backend.dto.OrderItemDTO;
import com.auth.backend.entity.*;
import com.auth.backend.exception.BadRequestException;
import com.auth.backend.exception.ResourceNotFoundException;
import com.auth.backend.repository.CouponRepository;
import com.auth.backend.repository.OrderRepository;
import com.auth.backend.repository.ToyRepository;
import com.auth.backend.repository.UserRepository;
import com.auth.backend.service.CouponService;
import com.auth.backend.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    private final OrderRepository orderRepository;
    private final ToyRepository toyRepository;
    private final UserRepository userRepository;
    private final CouponRepository couponRepository;
    private final CouponService couponService;

    public OrderServiceImpl(OrderRepository orderRepository,
                            ToyRepository toyRepository,
                            UserRepository userRepository,
                            CouponRepository couponRepository,
                            CouponService couponService) {
        this.orderRepository = orderRepository;
        this.toyRepository = toyRepository;
        this.userRepository = userRepository;
        this.couponRepository = couponRepository;
        this.couponService = couponService;
    }

    @Override
    @Transactional
    public OrderDTO createOrder(CreateOrderRequest request, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Order order = new Order();
        String orderNum = (request.getOrderNumber() != null && !request.getOrderNumber().isBlank())
                ? request.getOrderNumber().trim()
                : "ORD-" + System.currentTimeMillis();

        order.setOrderNumber(orderNum);
        order.setUserId(user.getId());
        order.setCustomerName(user.getFullName());
        order.setCustomerEmail(user.getEmail());
        order.setShippingAddress(request.getShippingAddress() != null && !request.getShippingAddress().isBlank()
                ? request.getShippingAddress().trim()
                : (user.getDefaultAddress() != null && !user.getDefaultAddress().isBlank() ? user.getDefaultAddress() : "Default Delivery Address"));
        order.setShippingCity(request.getShippingCity() != null && !request.getShippingCity().isBlank()
                ? request.getShippingCity().trim()
                : (user.getDefaultCity() != null && !user.getDefaultCity().isBlank() ? user.getDefaultCity() : "Mumbai"));
        order.setShippingPincode(request.getShippingPincode() != null && !request.getShippingPincode().isBlank()
                ? request.getShippingPincode().trim()
                : (user.getDefaultPincode() != null && !user.getDefaultPincode().isBlank() ? user.getDefaultPincode() : "400001"));
        order.setShippingPhone(request.getShippingPhone() != null && !request.getShippingPhone().isBlank()
                ? request.getShippingPhone().trim() : user.getMobileNumber());
        order.setPaymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : "CARD");
        order.setGiftWrap(request.isGiftWrap());
        order.setGiftMessage(request.isGiftWrap() && request.getGiftMessage() != null && !request.getGiftMessage().isBlank()
                ? request.getGiftMessage().trim()
                : null);
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentStatus("PENDING");

        BigDecimal subtotal = BigDecimal.ZERO;
        for (CreateOrderRequest.OrderLineInput line : request.getItems()) {
            Toy toy = toyRepository.findById(line.getToyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Toy not found with id: " + line.getToyId()));

            int qty = Math.max(1, line.getQuantity());
            if (toy.getStockQuantity() < qty) {
                throw new BadRequestException("Insufficient stock for " + toy.getName() + " (Available: " + toy.getStockQuantity() + ")");
            }

            toy.setStockQuantity(toy.getStockQuantity() - qty);
            toyRepository.save(toy);

            OrderItem item = new OrderItem(
                    toy.getId(),
                    toy.getName(),
                    toy.getBrand(),
                    toy.getImageUrl(),
                    qty,
                    toy.getPrice()
            );
            order.addItem(item);
            subtotal = subtotal.add(item.getLineTotal());
        }

        order.setSubtotal(subtotal);

        BigDecimal discount = BigDecimal.ZERO;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            CouponDTO validCoupon = couponService.validateCoupon(request.getCouponCode().trim(), subtotal);
            if (validCoupon.getDiscountType() == DiscountType.PERCENTAGE) {
                discount = subtotal.multiply(validCoupon.getDiscountValue())
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            } else {
                discount = validCoupon.getDiscountValue().min(subtotal);
            }
            order.setCouponCode(validCoupon.getCode());

            Coupon couponEntity = couponRepository.findByCodeIgnoreCase(validCoupon.getCode()).orElse(null);
            if (couponEntity != null) {
                couponEntity.setUsedCount(couponEntity.getUsedCount() + 1);
                couponRepository.save(couponEntity);
            }
        }

        order.setDiscountAmount(discount);
        order.setTotalAmount(subtotal.subtract(discount).max(BigDecimal.ZERO));

        Order saved = orderRepository.save(order);
        log.info("Created order {} for user {} (Total: ₹{})", saved.getOrderNumber(), userEmail, saved.getTotalAmount());
        return mapToDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDTO> getMyOrders(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderDTO> getAdminOrders(OrderStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size));
        Page<Order> orderPage = (status != null)
                ? orderRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                : orderRepository.findAllByOrderByCreatedAtDesc(pageable);
        return orderPage.map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDTO getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
        return mapToDTO(order);
    }

    @Override
    @Transactional
    public OrderDTO updateOrderStatus(Long id, OrderStatus newStatus) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));

        OrderStatus previousStatus = order.getStatus();
        if (previousStatus == newStatus) {
            return mapToDTO(order);
        }

        boolean wasCancelledOrRefunded = (previousStatus == OrderStatus.CANCELLED || previousStatus == OrderStatus.REFUNDED);
        boolean becomingCancelled = (newStatus == OrderStatus.CANCELLED);

        // Automatically restore toy stock when order transitions to CANCELLED
        if (becomingCancelled && !wasCancelledOrRefunded) {
            for (OrderItem item : order.getItems()) {
                toyRepository.findById(item.getToyId()).ifPresent(toy -> {
                    toy.setStockQuantity(toy.getStockQuantity() + item.getQuantity());
                    toyRepository.save(toy);
                    log.info("Restored {} units of toy '{}' (ID: {}) due to order {} cancellation",
                            item.getQuantity(), toy.getName(), toy.getId(), order.getOrderNumber());
                });
            }
        } else if (wasCancelledOrRefunded && newStatus != OrderStatus.CANCELLED && newStatus != OrderStatus.REFUNDED) {
            // Re-deduct stock if moving out of CANCELLED/REFUNDED back to an active state
            for (OrderItem item : order.getItems()) {
                toyRepository.findById(item.getToyId()).ifPresent(toy -> {
                    if (toy.getStockQuantity() < item.getQuantity()) {
                        throw new BadRequestException("Insufficient stock to reactivate order for " + toy.getName());
                    }
                    toy.setStockQuantity(toy.getStockQuantity() - item.getQuantity());
                    toyRepository.save(toy);
                });
            }
        }

        order.setStatus(newStatus);
        if (newStatus == OrderStatus.REFUNDED) {
            order.setPaymentStatus("REFUNDED");
        } else if (newStatus == OrderStatus.DELIVERED && "PENDING".equalsIgnoreCase(order.getPaymentStatus())) {
            order.setPaymentStatus("PAID");
        }

        Order updated = orderRepository.save(order);
        log.info("Order {} status updated: {} -> {}", updated.getOrderNumber(), previousStatus, newStatus);
        return mapToDTO(updated);
    }

    @Override
    @Transactional
    public OrderDTO cancelMyOrder(Long id, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));

        if (!order.getUserId().equals(user.getId())) {
            throw new BadRequestException("You are not authorized to cancel this order");
        }
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new BadRequestException("Only PENDING or CONFIRMED orders can be cancelled (current: " + order.getStatus() + ")");
        }

        return updateOrderStatus(id, OrderStatus.CANCELLED);
    }

    public OrderDTO mapToDTO(Order order) {
        OrderDTO dto = new OrderDTO();
        dto.setId(order.getId());
        dto.setOrderNumber(order.getOrderNumber());
        dto.setUserId(order.getUserId());
        dto.setCustomerName(order.getCustomerName());
        dto.setCustomerEmail(order.getCustomerEmail());
        dto.setShippingAddress(order.getShippingAddress());
        dto.setShippingCity(order.getShippingCity());
        dto.setShippingPincode(order.getShippingPincode());
        dto.setShippingPhone(order.getShippingPhone());
        dto.setSubtotal(order.getSubtotal());
        dto.setDiscountAmount(order.getDiscountAmount());
        dto.setCouponCode(order.getCouponCode());
        dto.setTotalAmount(order.getTotalAmount());
        dto.setStatus(order.getStatus());
        dto.setPaymentStatus(order.getPaymentStatus());
        dto.setPaymentMethod(order.getPaymentMethod());
        dto.setGiftWrap(order.isGiftWrap());
        dto.setGiftMessage(order.getGiftMessage());
        dto.setCreatedAt(order.getCreatedAt());
        dto.setUpdatedAt(order.getUpdatedAt());

        List<OrderItemDTO> itemDtos = order.getItems().stream().map(item -> {
            OrderItemDTO iDto = new OrderItemDTO();
            iDto.setId(item.getId());
            iDto.setToyId(item.getToyId());
            iDto.setToyName(item.getToyName());
            iDto.setBrand(item.getBrand());
            iDto.setImageUrl(item.getImageUrl());
            iDto.setQuantity(item.getQuantity());
            iDto.setUnitPrice(item.getUnitPrice());
            iDto.setLineTotal(item.getLineTotal());
            return iDto;
        }).collect(Collectors.toList());

        dto.setItems(itemDtos);
        return dto;
    }
}
