package com.auth.backend.service.impl;

import com.auth.backend.dto.ToyDTO;
import com.auth.backend.entity.StockAlert;
import com.auth.backend.entity.Toy;
import com.auth.backend.entity.User;
import com.auth.backend.exception.ResourceNotFoundException;
import com.auth.backend.repository.StockAlertRepository;
import com.auth.backend.repository.ToyRepository;
import com.auth.backend.repository.UserRepository;
import com.auth.backend.service.StockAlertService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class StockAlertServiceImpl implements StockAlertService {

    private final StockAlertRepository stockAlertRepository;
    private final UserRepository userRepository;
    private final ToyRepository toyRepository;

    public StockAlertServiceImpl(StockAlertRepository stockAlertRepository,
                                 UserRepository userRepository,
                                 ToyRepository toyRepository) {
        this.stockAlertRepository = stockAlertRepository;
        this.userRepository = userRepository;
        this.toyRepository = toyRepository;
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ToyDTO> getMyAlerts(String userEmail) {
        User user = findUser(userEmail);
        return stockAlertRepository.findByUserIdWithToyOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(alert -> ToyDTO.fromEntity(alert.getToy()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> getMyAlertToyIds(String userEmail) {
        User user = findUser(userEmail);
        return stockAlertRepository.findToyIdsByUserId(user.getId());
    }

    @Override
    @Transactional
    public Map<String, Object> toggleAlert(Long toyId, String userEmail) {
        User user = findUser(userEmail);
        Toy toy = toyRepository.findById(toyId)
                .orElseThrow(() -> new ResourceNotFoundException("Toy not found with id: " + toyId));

        Optional<StockAlert> existing = stockAlertRepository.findByUser_IdAndToy_Id(user.getId(), toyId);
        boolean subscribed;
        if (existing.isPresent()) {
            stockAlertRepository.delete(existing.get());
            subscribed = false;
        } else {
            stockAlertRepository.save(new StockAlert(user, toy));
            subscribed = true;
        }

        return Map.of(
                "subscribed", subscribed,
                "toyId", toyId,
                "alertIds", stockAlertRepository.findToyIdsByUserId(user.getId())
        );
    }
}
