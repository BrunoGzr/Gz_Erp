package com.erpapi.gzerp.resources;

import com.erpapi.gzerp.dto.Products.MarketplaceSyncRequest;
import com.erpapi.gzerp.dto.Products.MarketplaceSyncResponse;
import com.erpapi.gzerp.services.PythonService;
import com.erpapi.gzerp.services.rabbitMq.PublisherService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/internal")
public class RabbitmqResources {

    private final PythonService pythonService;

    public RabbitmqResources(PythonService pythonService) {
        this.pythonService = pythonService;
    }



    @GetMapping("/{marketplaceTokensId}/{tenantPublicId}")
    public ResponseEntity<MarketplaceSyncResponse> getAccessToken(
            @PathVariable(required = true) UUID marketplaceTokensId,
            @PathVariable(required = true) UUID tenantPublicId

    ){

        return ResponseEntity.ok(pythonService.getAccessToken(marketplaceTokensId, tenantPublicId));

    }


}
