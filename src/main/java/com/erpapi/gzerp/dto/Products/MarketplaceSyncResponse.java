package com.erpapi.gzerp.dto.Products;

import com.erpapi.gzerp.enums.Marketplace;

import java.util.UUID;

public record MarketplaceSyncResponse(
        Marketplace marketplace,
        UUID marketplaceAccountId,
        String accessToken,
        String accessExpiresIn,
        UUID tenantId

) {
}
