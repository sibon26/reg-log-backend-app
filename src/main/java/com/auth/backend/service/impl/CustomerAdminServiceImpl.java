package com.auth.backend.service.impl;

import com.auth.backend.dto.CustomerSummaryDTO;
import com.auth.backend.entity.Order;
import com.auth.backend.entity.OrderStatus;
import com.auth.backend.entity.User;
import com.auth.backend.exception.BadRequestException;
import com.auth.backend.exception.ResourceNotFoundException;
import com.auth.backend.repository.AuthSessionRepository;
import com.auth.backend.repository.OrderRepository;
import com.auth.backend.repository.UserRepository;
import com.auth.backend.service.CustomerAdminService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CustomerAdminServiceImpl implements CustomerAdminService {

    private static final Logger log = LoggerFactory.getLogger(CustomerAdminServiceImpl.class);

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final AuthSessionRepository authSessionRepository;

    public CustomerAdminServiceImpl(UserRepository userRepository,
                                    OrderRepository orderRepository,
                                    AuthSessionRepository authSessionRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.authSessionRepository = authSessionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerSummaryDTO> getAllCustomers(String search) {
        List<User> customers = userRepository.findByRoleOrderByCreatedAtDesc("ROLE_USER");
        String query = (search != null && !search.isBlank()) ? search.trim().toLowerCase() : null;

        return customers.stream()
                .filter(u -> query == null
                        || u.getFullName().toLowerCase().contains(query)
                        || u.getEmail().toLowerCase().contains(query)
                        || u.getMobileNumber().contains(query))
                .map(this::mapToSummary)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerSummaryDTO> getCustomersPaged(String search, int page, int size) {
        String query = (search != null && !search.isBlank()) ? search.trim() : null;
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)), Sort.by(Sort.Direction.DESC, "createdAt"));
        return userRepository.searchCustomers("ROLE_USER", query, pageable).map(this::mapToSummary);
    }

    @Override
    @Transactional
    public CustomerSummaryDTO toggleCustomerStatus(Long id, Boolean enabled) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));

        if ("ROLE_ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new BadRequestException("Cannot block an administrator account");
        }

        boolean nextStatus = (enabled != null) ? enabled : !user.isEnabled();
        user.setEnabled(nextStatus);
        User updated = userRepository.save(user);

        if (!nextStatus) {
            authSessionRepository.revokeAllByUserId(updated.getId());
            log.warn("Customer {} blocked by admin; revoked active JWT sessions.", updated.getEmail());
        } else {
            log.info("Customer {} re-enabled by admin.", updated.getEmail());
        }

        return mapToSummary(updated);
    }

    private CustomerSummaryDTO mapToSummary(User user) {
        List<Order> userOrders = orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        BigDecimal totalSpend = userOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED && o.getStatus() != OrderStatus.REFUNDED)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        CustomerSummaryDTO dto = new CustomerSummaryDTO();
        dto.setId(user.getId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setMobileNumber(user.getMobileNumber());
        dto.setEnabled(user.isEnabled());
        dto.setTotalOrders(userOrders.size());
        dto.setTotalSpend(totalSpend);
        dto.setCreatedAt(user.getCreatedAt());
        return dto;
    }
}
