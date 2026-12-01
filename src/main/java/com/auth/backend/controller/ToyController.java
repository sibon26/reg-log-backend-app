package com.auth.backend.controller;

import com.auth.backend.dto.ApiResponse;
import com.auth.backend.dto.ToyDTO;
import com.auth.backend.entity.ToyCategory;
import com.auth.backend.service.ToyService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/toys")
public class ToyController {

    private final ToyService toyService;

    public ToyController(ToyService toyService) {
        this.toyService = toyService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getToys(
            @RequestParam(required = false) ToyCategory category,
            @RequestParam(required = false) String ageGroup,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String material,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Boolean safetyOnly,
            @RequestParam(required = false) Boolean inStockOnly,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String search
    ) {
        List<ToyDTO> toys = toyService.getAllToys(category, ageGroup, brand, material, minRating, safetyOnly, inStockOnly, minPrice, maxPrice, search);
        return ResponseEntity.ok(ApiResponse.success("Toys retrieved successfully", toys));
    }

    /**
     * GET /api/toys/paged - Paginated endpoint built for 850+ catalog items.
     */
    @GetMapping("/paged")
    public ResponseEntity<ApiResponse> getToysPaged(
            @RequestParam(required = false) ToyCategory category,
            @RequestParam(required = false) String ageGroup,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String material,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Boolean safetyOnly,
            @RequestParam(required = false) Boolean inStockOnly,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "featured") String sortBy,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "24") int size
    ) {
        Page<ToyDTO> paged = toyService.getToysPaged(
                category, ageGroup, brand, material, minRating, safetyOnly, inStockOnly,
                false, minPrice, maxPrice, search, sortBy, page, size
        );
        return ResponseEntity.ok(ApiResponse.success("Paginated toys retrieved successfully", paged));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getToyById(@PathVariable Long id) {
        ToyDTO toy = toyService.getToyById(id);
        return ResponseEntity.ok(ApiResponse.success("Toy retrieved successfully", toy));
    }

    @PostMapping
    public ResponseEntity<ApiResponse> createToy(@Valid @RequestBody ToyDTO toyDTO) {
        ToyDTO created = toyService.createToy(toyDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Toy product created successfully", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updateToy(@PathVariable Long id, @Valid @RequestBody ToyDTO toyDTO) {
        ToyDTO updated = toyService.updateToy(id, toyDTO);
        return ResponseEntity.ok(ApiResponse.success("Toy product updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteToy(@PathVariable Long id) {
        toyService.deleteToy(id);
        return ResponseEntity.ok(ApiResponse.success("Toy product deleted successfully"));
    }
}
