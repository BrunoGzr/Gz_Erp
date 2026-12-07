package com.erpapi.gzerp.services.rabbitMq;


import com.erpapi.gzerp.services.PythonService;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class ListenerService {

    private final PythonService pythonService;
    private static final String HEADER_SIGN = "X-sign";
    private static final String HEADER_TIME = "X-timestamp";

    public ListenerService(PythonService pythonService) {
        this.pythonService = pythonService;
    }

//    @RabbitListener(queues = "products.sync.response")
//    public void onPythonResponse(
//            Message message,
//            Channel channel,
//            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag,
//            @Header(name = HEADER_SIGN, required = false) String receivedSign,
//            @Header(name = HEADER_TIME, required = false) String timestampReceived) throws IOException{
//
//
//        if (receivedSign == null || timestampReceived == null){
//            channel.basicNack(deliveryTag,false,false);
//        }
//
//
//        if (pythonService.verifyAuthenticity(message,);)
//
//    }

}
