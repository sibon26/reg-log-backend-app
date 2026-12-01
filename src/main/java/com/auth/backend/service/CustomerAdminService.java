package com.auth.backend.service;

import com.auth.backend.dto.CustomerSummaryDTO;
import org.springframework.data.domain.Page;
import java.util.List;

public interface CustomerAdminService {
    List<CustomerSummaryDTO> getAllCustomers(String search);
    Page<CustomerSummaryDTO> getCustomersPaged(String search, int page, int size);
    CustomerSummaryDTO toggleCustomerStatus(Long id, Boolean enabled);
}
