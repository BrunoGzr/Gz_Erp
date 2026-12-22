package com.erpapi.gzerp.dto.Products;

import com.erpapi.gzerp.enums.Marketplace;

import java.util.UUID;

public record MarketplaceSyncQueue(
        UUID marketplaceTokenId,
        UUID tenantId,
        Marketplace marketplace,
        UUID syncId

) {
}
