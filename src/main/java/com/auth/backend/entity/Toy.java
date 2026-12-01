package com.auth.backend.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "toys")
public class Toy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 100)
    private String brand;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private ToyCategory category;

    @Column(name = "age_group", nullable = false, length = 30)
    private String ageGroup; // e.g. "0-2 yrs", "3-5 yrs", "6-8 yrs", "9-12 yrs", "12+ yrs"

    @Column(nullable = false, length = 60)
    private String material; // "Wood", "Plastic", "Plush", "Die-Cast Metal"

    @Column(name = "safety_certified", nullable = false)
    private boolean safetyCertified = true;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(precision = 10, scale = 2)
    private BigDecimal mrp;

    @Column(name = "discount_price", precision = 10, scale = 2)
    private BigDecimal discountPrice;

    @Column(name = "safety_certification", length = 80)
    private String safetyCertification = "BIS IS-9873 / ASTM F963";

    @Column(name = "is_featured", columnDefinition = "TINYINT(1) DEFAULT 0")
    private Boolean featured = false;

    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity = 50;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "rating")
    private Double rating = 4.8;

    @Column(name = "review_count")
    private Integer reviewCount = 120;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Toy() {}

    public Toy(Long id, String name, String brand, ToyCategory category, String ageGroup,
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

        public Toy build() {
            return new Toy(id, name, brand, category, ageGroup, material, safetyCertified,
                    price, mrp, stockQuantity, imageUrl, description, rating, reviewCount,
                    createdAt, updatedAt);
        }
    }

    // Getters and Setters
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

    public BigDecimal getDiscountPrice() { return discountPrice; }
    public void setDiscountPrice(BigDecimal discountPrice) { this.discountPrice = discountPrice; }

    public String getSafetyCertification() { return safetyCertification; }
    public void setSafetyCertification(String safetyCertification) { this.safetyCertification = safetyCertification; }

    public boolean isFeatured() { return Boolean.TRUE.equals(featured); }
    public Boolean getFeatured() { return featured; }
    public void setFeatured(Boolean featured) { this.featured = featured; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
