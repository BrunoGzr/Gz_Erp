package com.erpapi.gzerp.resources;

import com.erpapi.gzerp.services.rabbitMq.PublisherService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/queue")
public class RabbitmqResources {

    private final PublisherService publisherService;

    public RabbitmqResources(PublisherService publisherService) {
        this.publisherService = publisherService;
    }

    @PostMapping("/test/{mensagem}")
    public ResponseEntity<String> test(@PathVariable String mensagem){
        publisherService.publishSyncQueue(mensagem);
        return ResponseEntity.noContent().build();

    }


}
