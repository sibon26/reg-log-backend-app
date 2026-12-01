package com.auth.backend.controller;

import com.auth.backend.dto.ApiResponse;
import com.auth.backend.dto.CustomerSummaryDTO;
import com.auth.backend.service.CustomerAdminService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/customers")
public class AdminCustomerController {

    private final CustomerAdminService customerAdminService;

    public AdminCustomerController(CustomerAdminService customerAdminService) {
        this.customerAdminService = customerAdminService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getCustomers(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        Page<CustomerSummaryDTO> customers = customerAdminService.getCustomersPaged(search, page, size);
        return ResponseEntity.ok(ApiResponse.success("Customers retrieved", customers));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse> toggleCustomerStatus(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Boolean> body
    ) {
        Boolean enabled = (body != null) ? body.get("enabled") : null;
        CustomerSummaryDTO updated = customerAdminService.toggleCustomerStatus(id, enabled);
        String msg = updated.isEnabled() ? "Customer account activated" : "Customer account suspended";
        return ResponseEntity.ok(ApiResponse.success(msg, updated));
    }
}
