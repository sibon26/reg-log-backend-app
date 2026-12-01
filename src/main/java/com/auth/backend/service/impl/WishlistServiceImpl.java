package com.auth.backend.service.impl;

import com.auth.backend.dto.ToyDTO;
import com.auth.backend.entity.Toy;
import com.auth.backend.entity.User;
import com.auth.backend.entity.WishlistItem;
import com.auth.backend.exception.ResourceNotFoundException;
import com.auth.backend.repository.ToyRepository;
import com.auth.backend.repository.UserRepository;
import com.auth.backend.repository.WishlistItemRepository;
import com.auth.backend.service.WishlistService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class WishlistServiceImpl implements WishlistService {

    private static final Logger log = LoggerFactory.getLogger(WishlistServiceImpl.class);

    private final WishlistItemRepository wishlistItemRepository;
    private final UserRepository userRepository;
    private final ToyRepository toyRepository;

    public WishlistServiceImpl(WishlistItemRepository wishlistItemRepository,
                               UserRepository userRepository,
                               ToyRepository toyRepository) {
        this.wishlistItemRepository = wishlistItemRepository;
        this.userRepository = userRepository;
        this.toyRepository = toyRepository;
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ToyDTO> getMyWishlist(String userEmail) {
        User user = findUser(userEmail);
        return wishlistItemRepository.findByUserIdWithToyOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(item -> ToyDTO.fromEntity(item.getToy()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> getMyWishlistIds(String userEmail) {
        User user = findUser(userEmail);
        return wishlistItemRepository.findToyIdsByUserId(user.getId());
    }

    @Override
    @Transactional
    public Map<String, Object> toggleWishlist(Long toyId, String userEmail) {
        User user = findUser(userEmail);
        Toy toy = toyRepository.findById(toyId)
                .orElseThrow(() -> new ResourceNotFoundException("Toy not found with id: " + toyId));

        Optional<WishlistItem> existing = wishlistItemRepository.findByUser_IdAndToy_Id(user.getId(), toyId);
        boolean wishlisted;
        if (existing.isPresent()) {
            wishlistItemRepository.delete(existing.get());
            wishlisted = false;
            log.info("Removed toy {} from wishlist for {}", toyId, userEmail);
        } else {
            wishlistItemRepository.save(new WishlistItem(user, toy));
            wishlisted = true;
            log.info("Added toy {} to wishlist for {}", toyId, userEmail);
        }

        List<Long> updatedIds = wishlistItemRepository.findToyIdsByUserId(user.getId());
        return Map.of(
                "wishlisted", wishlisted,
                "toyId", toyId,
                "wishlistIds", updatedIds
        );
    }

    @Override
    @Transactional
    public List<Long> removeFromWishlist(Long toyId, String userEmail) {
        User user = findUser(userEmail);
        wishlistItemRepository.deleteByUser_IdAndToy_Id(user.getId(), toyId);
        return wishlistItemRepository.findToyIdsByUserId(user.getId());
    }

    @Override
    @Transactional
    public List<ToyDTO> syncWishlist(List<Long> toyIds, String userEmail) {
        User user = findUser(userEmail);
        if (toyIds != null) {
            for (Long toyId : toyIds) {
                if (toyId != null && !wishlistItemRepository.existsByUser_IdAndToy_Id(user.getId(), toyId)) {
                    toyRepository.findById(toyId).ifPresent(toy ->
                            wishlistItemRepository.save(new WishlistItem(user, toy)));
                }
            }
        }
        return wishlistItemRepository.findByUserIdWithToyOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(item -> ToyDTO.fromEntity(item.getToy()))
                .collect(Collectors.toList());
    }
}
