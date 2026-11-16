package com.erpapi.gzerp.dto.Products;

import com.erpapi.gzerp.enums.ProductPricingMode;
import com.erpapi.gzerp.enums.ProductStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.annotation.Nullable;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public class ProductUpdateDto {

    @Size(max = 256)
    private String name;

    @NotNull
    private UUID publicId;

    @PositiveOrZero
    private Integer stock;

    @Digits(integer = 10 , fraction = 2)
    @Positive
    private BigDecimal baseSellPrice;

    @Digits(integer = 10, fraction = 2)
    @PositiveOrZero
    private BigDecimal costPrice;

    @Size(max = 500)
    @URL
    private String imageUrl;

    @Size(max = 50)
    private String sku;

    @PositiveOrZero
    private Integer minStock;

    @Enumerated
    private ProductStatus status;

    private List<UUID> categoryIds;

    @Nullable
    private String description;

    @Nullable
    private String eanGtin;

    @Nullable
    @Positive
    private BigDecimal weigth;

    @Nullable
    @Positive
    private Integer packageLengthMM;

    @Nullable
    @Positive
    private Integer packageWidthMM;

    @Nullable
    @Positive
    private Integer packageHeightMM;

    @Nullable
    @Enumerated
    private ProductPricingMode pricingMode;

    @Nullable
    @Positive
    private BigDecimal targetMarginPercent;

    @Nullable
    @Positive
    private BigDecimal targetProfitAmount;

    @Nullable
    @Positive
    private BigDecimal minPrice;

    @Nullable
    @Positive
    private BigDecimal maxPrice;

    @Nullable
    private Boolean autoPricing;


    public ProductUpdateDto() {
    }

    @JsonIgnore
    @AssertTrue(message = "Inform all the package dimensions, or none")
    public boolean isPackageDimensionsComplete(){
        boolean any = weigth != null
                || packageHeightMM != null
                || packageLengthMM != null
                || packageWidthMM != null;

        boolean all = weigth != null
                && packageWidthMM != null
                && packageLengthMM != null
                && packageHeightMM != null;

        return !any || all;

    }

    @Nullable
    public String getEanGtin() {
        return eanGtin;
    }

    public void setEanGtin(@Nullable String eanGtin) {
        this.eanGtin = eanGtin;
    }

    @Nullable
    public String getDescription() {
        return description;
    }

    public void setDescription(@Nullable String description) {
        this.description = description;
    }

    @Nullable
    public BigDecimal getWeigth() {
        return weigth;
    }

    public void setWeigth(@Nullable BigDecimal weigth) {
        this.weigth = weigth;
    }

    @Nullable
    public Integer getPackageLengthMM() {
        return packageLengthMM;
    }

    public void setPackageLengthMM(@Nullable Integer packageLengthMM) {
        this.packageLengthMM = packageLengthMM;
    }

    @Nullable
    public Integer getPackageWidthMM() {
        return packageWidthMM;
    }

    public void setPackageWidthMM(@Nullable Integer packageWidthMM) {
        this.packageWidthMM = packageWidthMM;
    }

    @Nullable
    public Integer getPackageHeightMM() {
        return packageHeightMM;
    }

    public void setPackageHeightMM(@Nullable Integer packageHeightMM) {
        this.packageHeightMM = packageHeightMM;
    }

    public ProductPricingMode getPricingMode() {
        return pricingMode;
    }

    public void setPricingMode(ProductPricingMode pricingMode) {
        this.pricingMode = pricingMode;
    }

    @Nullable
    public BigDecimal getTargetMarginPercent() {
        return targetMarginPercent;
    }

    public void setTargetMarginPercent(@Nullable BigDecimal targetMarginPercent) {
        this.targetMarginPercent = targetMarginPercent;
    }

    @Nullable
    public BigDecimal getTargetProfitAmount() {
        return targetProfitAmount;
    }

    public void setTargetProfitAmount(@Nullable BigDecimal targetProfitAmount) {
        this.targetProfitAmount = targetProfitAmount;
    }

    @Nullable
    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(@Nullable BigDecimal minPrice) {
        this.minPrice = minPrice;
    }

    @Nullable
    public BigDecimal getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(@Nullable BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
    }

    public Boolean getAutoPricing() {
        return autoPricing;
    }

    public void setAutoPricing(Boolean autoPricing) {
        this.autoPricing = autoPricing;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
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

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Integer getMinStock() {
        return minStock;
    }

    public void setMinStock(Integer minStock) {
        this.minStock = minStock;
    }

    public List<UUID> getCategoryIds() {
        return categoryIds;
    }

    public void setCategoryIds(List<UUID> categoryIds) {
        this.categoryIds = categoryIds;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public void setStatus(ProductStatus status) {
        this.status = status;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public void setPublicId(UUID publicId) {
        this.publicId = publicId;
    }
}
