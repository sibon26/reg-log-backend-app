package com.auth.backend.service;

import com.auth.backend.dto.ToyDTO;

import java.util.List;
import java.util.Map;

public interface StockAlertService {
    List<ToyDTO> getMyAlerts(String userEmail);
    List<Long> getMyAlertToyIds(String userEmail);
    Map<String, Object> toggleAlert(Long toyId, String userEmail);
}
