package com.auth.backend.controller;

import com.auth.backend.dto.ApiResponse;
import com.auth.backend.dto.DashboardStatsDTO;
import com.auth.backend.entity.Payment;
import com.auth.backend.repository.PaymentRepository;
import com.auth.backend.service.AdminDashboardService;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminDashboardController {

    private final AdminDashboardService dashboardService;
    private final PaymentRepository paymentRepository;

    public AdminDashboardController(AdminDashboardService dashboardService,
                                    PaymentRepository paymentRepository) {
        this.dashboardService = dashboardService;
        this.paymentRepository = paymentRepository;
    }

    @GetMapping("/dashboard/stats")
    public ResponseEntity<ApiResponse> getDashboardStats() {
        DashboardStatsDTO stats = dashboardService.getDashboardStats();
        return ResponseEntity.ok(ApiResponse.success("Dashboard analytics retrieved", stats));
    }

    @GetMapping("/payments")
    public ResponseEntity<ApiResponse> getAllPayments() {
        List<Payment> all = paymentRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(ApiResponse.success("All payment transactions retrieved", all));
    }
}
