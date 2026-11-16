package com.erpapi.gzerp.config.rabbitMq;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_NAME = "products.exchange";
    public static final String QUEUE_NAME = "products.sync.queue";
    public static final String ROUTING_KEY = "products.sync";

    @Bean
    public TopicExchange productsExchange() {
        // Exchange do tipo "topic" é versátil para futuras expansões de roteamento[reference:10]
        return new TopicExchange(EXCHANGE_NAME, true, false); // durable = true
    }

    @Bean
    public Queue productsQueue() {
        // Fila durável: sobrevive a reinicializações do RabbitMQ[reference:11]
        return QueueBuilder.durable(QUEUE_NAME).build();
    }

    @Bean
    public Binding productsBinding() {
        return BindingBuilder.bind(productsQueue()).to(productsExchange()).with(ROUTING_KEY);
    }
}