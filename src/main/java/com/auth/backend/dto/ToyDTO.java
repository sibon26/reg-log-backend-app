package com.auth.backend.dto;

import com.auth.backend.entity.Toy;
import com.auth.backend.entity.ToyCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ToyDTO {

    private Long id;

    @NotBlank(message = "Toy name is required")
    private String name;

    @NotBlank(message = "Brand is required")
    private String brand;

    @NotNull(message = "Category is required")
    private ToyCategory category;

    @NotBlank(message = "Age group is required")
    private String ageGroup;

    @NotBlank(message = "Material is required")
    private String material;

    private boolean safetyCertified = true;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "1.00", message = "Price must be at least ₹1.00")
    private BigDecimal price;

    private BigDecimal mrp;

    private BigDecimal discountPrice;

    private String safetyCertification = "BIS IS-9873 / ASTM F963";

    private boolean featured = false;

    private int stockQuantity = 50;

    private String imageUrl;

    private String description;

    private Double rating = 4.8;

    private Integer reviewCount = 120;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public ToyDTO() {}

    public ToyDTO(Long id, String name, String brand, ToyCategory category, String ageGroup,
                  String material, boolean safetyCertified, BigDecimal price, BigDecimal mrp,
                  int stockQuantity, String imageUrl, String description, Double rating,
                  Integer reviewCount, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.brand = brand;
        this.category = category;
        this.ageGroup = ageGroup;
        this.material = material;
        this.safetyCertified = safetyCertified;
        this.price = price;
        this.mrp = mrp;
        this.stockQuantity = stockQuantity;
        this.imageUrl = imageUrl;
        this.description = description;
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private Long id;
        private String name;
        private String brand;
        private ToyCategory category;
        private String ageGroup;
        private String material;
        private boolean safetyCertified = true;
        private BigDecimal price;
        private BigDecimal mrp;
        private int stockQuantity = 50;
        private String imageUrl;
        private String description;
        private Double rating = 4.8;
        private Integer reviewCount = 120;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Builder id(Long id) { this.id = id; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder brand(String brand) { this.brand = brand; return this; }
        public Builder category(ToyCategory category) { this.category = category; return this; }
        public Builder ageGroup(String ageGroup) { this.ageGroup = ageGroup; return this; }
        public Builder material(String material) { this.material = material; return this; }
        public Builder safetyCertified(boolean safetyCertified) { this.safetyCertified = safetyCertified; return this; }
        public Builder price(BigDecimal price) { this.price = price; return this; }
        public Builder mrp(BigDecimal mrp) { this.mrp = mrp; return this; }
        public Builder stockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; return this; }
        public Builder imageUrl(String imageUrl) { this.imageUrl = imageUrl; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder rating(Double rating) { this.rating = rating; return this; }
        public Builder reviewCount(Integer reviewCount) { this.reviewCount = reviewCount; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public ToyDTO build() {
            return new ToyDTO(id, name, brand, category, ageGroup, material, safetyCertified,
                    price, mrp, stockQuantity, imageUrl, description, rating, reviewCount,
                    createdAt, updatedAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public ToyCategory getCategory() { return category; }
    public void setCategory(ToyCategory category) { this.category = category; }

    public String getAgeGroup() { return ageGroup; }
    public void setAgeGroup(String ageGroup) { this.ageGroup = ageGroup; }

    public String getMaterial() { return material; }
    public void setMaterial(String material) { this.material = material; }

    public boolean isSafetyCertified() { return safetyCertified; }
    public void setSafetyCertified(boolean safetyCertified) { this.safetyCertified = safetyCertified; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public BigDecimal getMrp() { return mrp; }
    public void setMrp(BigDecimal mrp) { this.mrp = mrp; }

    public BigDecimal getDiscountPrice() { return discountPrice; }
    public void setDiscountPrice(BigDecimal discountPrice) { this.discountPrice = discountPrice; }

    public String getSafetyCertification() { return safetyCertification; }
    public void setSafetyCertification(String safetyCertification) { this.safetyCertification = safetyCertification; }

    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }

    public int getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }

    public Integer getReviewCount() { return reviewCount; }
    public void setReviewCount(Integer reviewCount) { this.reviewCount = reviewCount; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static ToyDTO fromEntity(Toy toy) {
        if (toy == null) return null;
        ToyDTO dto = ToyDTO.builder()
                .id(toy.getId())
                .name(toy.getName())
                .brand(toy.getBrand())
                .category(toy.getCategory())
                .ageGroup(toy.getAgeGroup())
                .material(toy.getMaterial())
                .safetyCertified(toy.isSafetyCertified())
                .price(toy.getPrice())
                .mrp(toy.getMrp())
                .stockQuantity(toy.getStockQuantity())
                .imageUrl(toy.getImageUrl())
                .description(toy.getDescription())
                .rating(toy.getRating())
                .reviewCount(toy.getReviewCount())
                .createdAt(toy.getCreatedAt())
                .updatedAt(toy.getUpdatedAt())
                .build();
        dto.setDiscountPrice(toy.getDiscountPrice());
        dto.setSafetyCertification(
                toy.getSafetyCertification() != null ? toy.getSafetyCertification() : "BIS IS-9873 / ASTM F963"
        );
        dto.setFeatured(toy.isFeatured());
        return dto;
    }
}
