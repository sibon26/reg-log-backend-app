package com.auth.backend.service.impl;

import com.auth.backend.dto.DashboardStatsDTO;
import com.auth.backend.dto.OrderDTO;
import com.auth.backend.dto.ToyDTO;
import com.auth.backend.entity.Order;
import com.auth.backend.entity.OrderStatus;
import com.auth.backend.repository.OrderRepository;
import com.auth.backend.repository.ToyRepository;
import com.auth.backend.repository.UserRepository;
import com.auth.backend.service.AdminDashboardService;
import com.auth.backend.service.ToyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private final OrderRepository orderRepository;
    private final ToyRepository toyRepository;
    private final UserRepository userRepository;
    private final ToyService toyService;
    private final OrderServiceImpl orderServiceImpl;

    public AdminDashboardServiceImpl(OrderRepository orderRepository,
                                     ToyRepository toyRepository,
                                     UserRepository userRepository,
                                     ToyService toyService,
                                     OrderServiceImpl orderServiceImpl) {
        this.orderRepository = orderRepository;
        this.toyRepository = toyRepository;
        this.userRepository = userRepository;
        this.toyService = toyService;
        this.orderServiceImpl = orderServiceImpl;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardStatsDTO getDashboardStats() {
        List<Order> allOrders = orderRepository.findAll();

        BigDecimal totalRevenue = allOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED
                        && o.getStatus() != OrderStatus.REFUNDED
                        && ("PAID".equalsIgnoreCase(o.getPaymentStatus())
                        || o.getStatus() == OrderStatus.DELIVERED
                        || o.getStatus() == OrderStatus.CONFIRMED
                        || o.getStatus() == OrderStatus.PACKED
                        || o.getStatus() == OrderStatus.SHIPPED))
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<ToyDTO> lowStockToys = toyService.getLowStockToys(10);
        List<OrderDTO> recentOrders = orderRepository.findTop5ByOrderByCreatedAtDesc()
                .stream()
                .map(orderServiceImpl::mapToDTO)
                .collect(Collectors.toList());

        // Aggregate revenue chart by order status / recent dates
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM");
        Map<String, BigDecimal> dailyRev = new LinkedHashMap<>();
        Map<String, Long> dailyCount = new LinkedHashMap<>();

        allOrders.stream()
                .filter(o -> o.getCreatedAt() != null && o.getStatus() != OrderStatus.CANCELLED && o.getStatus() != OrderStatus.REFUNDED)
                .sorted(Comparator.comparing(Order::getCreatedAt))
                .forEach(o -> {
                    String day = o.getCreatedAt().format(fmt);
                    dailyRev.merge(day, o.getTotalAmount(), BigDecimal::add);
                    dailyCount.merge(day, 1L, Long::sum);
                });

        List<DashboardStatsDTO.RevenuePoint> chart = dailyRev.entrySet().stream()
                .map(e -> new DashboardStatsDTO.RevenuePoint(e.getKey(), e.getValue(), dailyCount.getOrDefault(e.getKey(), 0L)))
                .collect(Collectors.toList());

        DashboardStatsDTO stats = new DashboardStatsDTO();
        stats.setTotalRevenue(totalRevenue);
        stats.setTotalOrders(allOrders.size());
        stats.setTotalCustomers(userRepository.countByRole("ROLE_USER"));
        stats.setTotalToys(toyRepository.count());
        stats.setLowStockCount(toyRepository.countByStockQuantityLessThan(10));
        stats.setLowStockToys(lowStockToys);
        stats.setRecentOrders(recentOrders);
        stats.setRevenueChart(chart);
        return stats;
    }
}
