package com.erpapi.gzerp.services.rabbitMq;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class ListenerService {


    @RabbitListener(queues = "products.sync")
    public void receiveSyncProduts(String test){
        System.out.println(test);
    }
}
