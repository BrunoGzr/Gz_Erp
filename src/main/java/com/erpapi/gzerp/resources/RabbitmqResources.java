package com.erpapi.gzerp.resources;

import com.erpapi.gzerp.dto.Products.MarketplaceSyncResponse;
import com.erpapi.gzerp.services.PythonService;
import com.erpapi.gzerp.services.rabbitMq.PublisherService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/internal")
public class RabbitmqResources {

    private final PublisherService publisherService;

    private final PythonService pythonService;

    public RabbitmqResources(PublisherService publisherService, PythonService pythonService) {
        this.publisherService = publisherService;
        this.pythonService = pythonService;
    }

    @PostMapping("/test/{mensagem}")
    public ResponseEntity<String> test(@PathVariable String mensagem){
        publisherService.publishSyncQueue(mensagem);
        return ResponseEntity.noContent().build();

    }

    @GetMapping("/{marketplaceTokensId}/{tenantPublicId}")
    public ResponseEntity<MarketplaceSyncResponse> getAccessToken(
            @PathVariable(required = true) UUID marketplaceTokensId,
            @PathVariable(required = true) UUID tenantPublicId

    ){

        return ResponseEntity.ok(pythonService.getAccessToken(marketplaceTokensId, tenantPublicId));

    }


}
