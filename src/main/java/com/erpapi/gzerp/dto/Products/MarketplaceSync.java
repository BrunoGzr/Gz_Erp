package com.erpapi.gzerp.dto.Products;

import com.erpapi.gzerp.enums.Marketplace;
import com.erpapi.gzerp.models.MarketplaceTokens;

public record MarketplaceSync(
        Marketplace marketplace,
        Long MarketplaceAccountId
) {
}
