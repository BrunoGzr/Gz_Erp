package com.erpapi.gzerp.dto.Products;

import com.erpapi.gzerp.dto.categories.CategorySummaryDto;
import com.erpapi.gzerp.enums.ProductPricingMode;
import com.erpapi.gzerp.enums.ProductStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ProductResponseDto {

    private UUID publicId;

    private String sku;

    private String name;

    private int stock;

    private BigDecimal baseSellPrice;

    private BigDecimal costPrice;

    private String imageUrl;

    private int sales;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Map<String, Long> listingCount;

    private int minStock;

    private List<CategorySummaryDto> categories;

    private ProductStatus status;

    private String eanGtin;

    private String description;

    private BigDecimal weight;

    private Integer packageLengthMM;

    private Integer packageWidthMM;

    private Integer packageHeightMM;

    private ProductPricingMode pricingMode;

    private BigDecimal targetProfitAmount;

    private BigDecimal targetMarginPercent;

    private LocalDateTime pricingUpdateAt;

    public ProductResponseDto() {
    }

    public UUID getPublicId() {
        return publicId;
    }

    public void setPublicId(UUID publicId) {
        this.publicId = publicId;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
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

    public void setBaseSellPrice(BigDecimal baseSellPrice) {
        this.baseSellPrice = baseSellPrice;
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

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Map<String, Long> getListingCount() {
        return listingCount;
    }

    public void setListingCount(Map<String, Long> listingCount) {
        this.listingCount = listingCount;
    }

    public int getMinStock() {
        return minStock;
    }

    public void setMinStock(int minStock) {
        this.minStock = minStock;
    }

    public List<CategorySummaryDto> getCategories() {
        return categories;
    }

    public void setCategories(List<CategorySummaryDto> categories) {
        this.categories = categories;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public void setStatus(ProductStatus status) {
        this.status = status;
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

    public BigDecimal getWeight() {
        return weight;
    }

    public void setWeight(BigDecimal weight) {
        this.weight = weight;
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

    public LocalDateTime getPricingUpdateAt() {
        return pricingUpdateAt;
    }

    public void setPricingUpdateAt(LocalDateTime pricingUpdateAt) {
        this.pricingUpdateAt = pricingUpdateAt;
    }

    public BigDecimal getTargetProfitAmount() {
        return targetProfitAmount;
    }

    public void setTargetProfitAmount(BigDecimal targetProfitAmount) {
        this.targetProfitAmount = targetProfitAmount;
    }
}
