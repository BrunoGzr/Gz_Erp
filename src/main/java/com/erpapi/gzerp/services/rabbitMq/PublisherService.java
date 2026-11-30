package com.erpapi.gzerp.services.rabbitMq;

import com.erpapi.gzerp.dto.Products.MarketplaceSync;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import javax.print.DocFlavor;

@Service
public class PublisherService {

    private final RabbitTemplate rabbitTemplate;

    private String productsSyncRoute = "products.sync";

    public PublisherService(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishSyncQueue(String message){
        rabbitTemplate.convertAndSend("products","products.sync", message);
    }




}
