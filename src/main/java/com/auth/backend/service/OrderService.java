package com.auth.backend.service;

import com.auth.backend.dto.CreateOrderRequest;
import com.auth.backend.dto.OrderDTO;
import com.auth.backend.entity.OrderStatus;
import org.springframework.data.domain.Page;

import java.util.List;

public interface OrderService {
    OrderDTO createOrder(CreateOrderRequest request, String userEmail);
    List<OrderDTO> getMyOrders(String userEmail);
    Page<OrderDTO> getAdminOrders(OrderStatus status, int page, int size);
    OrderDTO getOrderById(Long id);
    OrderDTO updateOrderStatus(Long id, OrderStatus newStatus);
    OrderDTO cancelMyOrder(Long id, String userEmail);
}
