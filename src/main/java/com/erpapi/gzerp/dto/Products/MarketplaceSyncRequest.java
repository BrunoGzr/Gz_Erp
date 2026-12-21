package com.erpapi.gzerp.dto.Products;

import com.erpapi.gzerp.enums.Marketplace;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record MarketplaceSyncRequest(
        @NotNull Marketplace marketplace
        ) {
}
