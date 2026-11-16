package com.erpapi.gzerp.models;

import com.erpapi.gzerp.enums.ProductPricingMode;
import com.erpapi.gzerp.enums.ProductStatus;
import jakarta.persistence.*;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.validation.constraints.Positive;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "products")
@DynamicInsert
public class Products {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 36)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID publicId;

    @Column(name = "sku", nullable = true, length = 50)
    private String sku;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id")
    private Tenants tenant;

    @Column(name = "active")
    private Boolean active;

    @Column(name = "name", nullable = false, length = 256)
    private String name;

    @Column(name = "stock", nullable = false)
    private int stock;

    @Column(name = "base_price", precision = 10, scale = 2)
    private BigDecimal baseSellPrice;

    @Column(name = "cost", nullable = false, precision = 10, scale = 2)
    private BigDecimal costPrice;

    @Column(name = "image", nullable = true, length = 500)
    private String imageUrl;

    @Column(name = "sales", nullable = false)
    private int sales;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @Column(name = "min_stock", nullable = false)
    private int minStock = 20;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "product_categories",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private Set<Categories> categories = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ProductStatus status;

    @Column(name = "eanGtin", length = 14)
    private String eanGtin;

    @Column(name = "description")
    private String description;

    @Column(name = "weigth")
    private BigDecimal weigth;

    @Column(name = "package_length_mm")
    @Positive
    private Integer packageLengthMM;

    @Column(name = "package_width_mm")
    @Positive
    private Integer packageWidthMM;

    @Column(name = "package_height_mm")
    @Positive
    private Integer packageHeightMM;

    @Column(name = "pricing_mode")
    @Enumerated(EnumType.STRING)
    private ProductPricingMode pricingMode;

    @Column(name = "target_margin_percent")
    @Positive
    private BigDecimal targetMarginPercent;

    @Column(name = "target_profit_amount")
    @Positive
    private BigDecimal targetProfitAmount;

    @Column(name = "min_price")
    @Positive
    private BigDecimal minPrice;

    @Column(name = "max_price")
    @Positive
    private BigDecimal maxPrice;

    @Column(name = "auto_pricing")
    private Boolean autoPricing;

    @Column(name = "pricing_update_at")
    private LocalDateTime pricingUpdateAt;

    public Products() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public void setPublicId(UUID publicId) {
        this.publicId = publicId;
    }

    public Tenants getTenant() {
        return tenant;
    }

    public void setTenant(Tenants tenant) {
        this.tenant = tenant;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public BigDecimal getBaseSellPrice() {
        return baseSellPrice;
    }

    public void setBaseSellPrice(BigDecimal basePrice) {
        this.baseSellPrice = basePrice;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public void setCostPrice(BigDecimal costPrice) {
        this.costPrice = costPrice;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public int getSales() {
        return sales;
    }

    public void setSales(int sales) {
        this.sales = sales;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public int getMinStock() {
        return minStock;
    }

    public void setMinStock(int minStock) {
        this.minStock = minStock;
    }

    public Set<Categories> getCategories() {
        return categories;
    }

    public void setCategories(Set<Categories> categories) {
        this.categories = categories;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public void setStatus(ProductStatus status) {
        this.status = status;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getEanGtin() {
        return eanGtin;
    }

    public void setEanGtin(String eanGtin) {
        this.eanGtin = eanGtin;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getWeigth() {
        return weigth;
    }

    public void setWeigth(BigDecimal weigth) {
        this.weigth = weigth;
    }

    public Integer getPackageLengthMM() {
        return packageLengthMM;
    }

    public void setPackageLengthMM(Integer packageLengthMM) {
        this.packageLengthMM = packageLengthMM;
    }

    public Integer getPackageWidthMM() {
        return packageWidthMM;
    }

    public void setPackageWidthMM(Integer packageWidthMM) {
        this.packageWidthMM = packageWidthMM;
    }

    public Integer getPackageHeightMM() {
        return packageHeightMM;
    }

    public void setPackageHeightMM(Integer packageHeightMM) {
        this.packageHeightMM = packageHeightMM;
    }

    public ProductPricingMode getPricingMode() {
        return pricingMode;
    }

    public void setPricingMode(ProductPricingMode pricingMode) {
        this.pricingMode = pricingMode;
    }

    public BigDecimal getTargetMarginPercent() {
        return targetMarginPercent;
    }

    public void setTargetMarginPercent(BigDecimal targetMarginPercent) {
        this.targetMarginPercent = targetMarginPercent;
    }

    public BigDecimal getTargetProfitAmount() {
        return targetProfitAmount;
    }

    public void setTargetProfitAmount(BigDecimal targetProfitAmount) {
        this.targetProfitAmount = targetProfitAmount;
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(BigDecimal minPrice) {
        this.minPrice = minPrice;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
    }

    public Boolean getAutoPricing() {
        return autoPricing;
    }

    public void setAutoPricing(Boolean autoPricing) {
        this.autoPricing = autoPricing;
    }

    public LocalDateTime getPricingUpdateAt() {
        return pricingUpdateAt;
    }

    public void setPricingUpdateAt(LocalDateTime pricingUpdateAt) {
        this.pricingUpdateAt = pricingUpdateAt;
    }
}