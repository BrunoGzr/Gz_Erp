package com.erpapi.gzerp.services.rabbitMq;
import com.erpapi.gzerp.enums.Marketplace;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;


@Service
public class PublisherService {

    private final RabbitTemplate rabbitTemplate;

    @Value("${PRODUCTS_SYNC_ROUTE}")
    private String productsSyncRoute;

    public PublisherService(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }



    public void publishSyncQueue(Message message, Marketplace marketplace) {
        rabbitTemplate.convertAndSend("products",productsSyncRoute + "." + marketplace.name().toLowerCase(), message);
    }




}
