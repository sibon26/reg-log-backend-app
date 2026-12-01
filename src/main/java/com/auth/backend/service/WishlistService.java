package com.auth.backend.service;

import com.auth.backend.dto.ToyDTO;

import java.util.List;
import java.util.Map;

public interface WishlistService {
    List<ToyDTO> getMyWishlist(String userEmail);
    List<Long> getMyWishlistIds(String userEmail);
    Map<String, Object> toggleWishlist(Long toyId, String userEmail);
    List<Long> removeFromWishlist(Long toyId, String userEmail);
    List<ToyDTO> syncWishlist(List<Long> toyIds, String userEmail);
}
