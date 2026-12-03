package com.erpapi.gzerp.services.rabbitMq;

import com.erpapi.gzerp.dto.Products.MarketplaceSync;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.print.DocFlavor;

@Service
public class PublisherService {

    private final RabbitTemplate rabbitTemplate;

    @Value("${PRODUCTS_SYNC_ROUTE}")
    private String productsSyncRoute;

    public PublisherService(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishSyncQueue(String message){
        rabbitTemplate.convertAndSend("products",productsSyncRoute, message);
    }




}
