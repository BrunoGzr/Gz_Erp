package com.erpapi.gzerp.dto.Products;

import java.util.UUID;

public record MarketplaceSyncQueue(
        UUID marketplaceTokenId,
        UUID tenantId
) {
}
