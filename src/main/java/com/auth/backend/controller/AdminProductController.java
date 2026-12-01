package com.auth.backend.controller;

import com.auth.backend.dto.ApiResponse;
import com.auth.backend.dto.StockUpdateRequest;
import com.auth.backend.dto.ToyDTO;
import com.auth.backend.entity.ToyCategory;
import com.auth.backend.service.ToyService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {

    private final ToyService toyService;

    public AdminProductController(ToyService toyService) {
        this.toyService = toyService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getProducts(
            @RequestParam(required = false) ToyCategory category,
            @RequestParam(required = false) String ageGroup,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String material,
            @RequestParam(required = false) Boolean lowStockOnly,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "newest") String sortBy,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Page<ToyDTO> toys = toyService.getToysPaged(
                category, ageGroup, brand, material, null, null, null, lowStockOnly,
                minPrice, maxPrice, search, sortBy, page, size
        );
        return ResponseEntity.ok(ApiResponse.success("Products retrieved", toys));
    }

    @PostMapping
    public ResponseEntity<ApiResponse> createProduct(@Valid @RequestBody ToyDTO toyDTO) {
        ToyDTO created = toyService.createToy(toyDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Toy product created successfully", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updateProduct(@PathVariable Long id, @Valid @RequestBody ToyDTO toyDTO) {
        ToyDTO updated = toyService.updateToy(id, toyDTO);
        return ResponseEntity.ok(ApiResponse.success("Toy product updated successfully", updated));
    }

    @PatchMapping("/{id}/stock")
    public ResponseEntity<ApiResponse> updateStock(@PathVariable Long id, @Valid @RequestBody StockUpdateRequest request) {
        ToyDTO updated = toyService.updateStock(id, request.getStockQuantity());
        return ResponseEntity.ok(ApiResponse.success("Stock updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteProduct(@PathVariable Long id) {
        toyService.deleteToy(id);
        return ResponseEntity.ok(ApiResponse.success("Toy product deleted successfully"));
    }
}
