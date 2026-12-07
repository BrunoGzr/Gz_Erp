package com.erpapi.gzerp.config;


import com.erpapi.gzerp.exceptionHandler.ApiExceptionHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.boot.amqp.autoconfigure.RabbitTemplateConfigurer;
import org.springframework.boot.amqp.autoconfigure.RabbitTemplateCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    private static final Logger log = LoggerFactory.getLogger(RabbitMQConfig.class);


    @Bean
    RabbitTemplateCustomizer rabbitTemplateCustomizer() {
        return template -> {
            template.setMandatory(true);

            template.setReturnsCallback(returned -> log.error(
                    "Unroutable: exchange={}, routingKey={}, reply={}",
                    returned.getExchange(), returned.getRoutingKey(), returned.getReplyText()));

            template.setConfirmCallback((correlation, ack, cause) -> {
                if (!ack) {
                    log.error("NACK correlation={} cause={}",
                            correlation != null ? correlation.getId() : null, cause);
                }
            });

            template.setMessageConverter(new JacksonJsonMessageConverter());
        };
    }

    @Bean
    public Declarables productsDeclarables(){

        DirectExchange products = new DirectExchange("products",true,false);

        Queue productsSync = QueueBuilder.durable("products.sync").build();
        Queue productsSyncResponse = QueueBuilder.durable("products.sync.response").build();



        return new Declarables(
                products, productsSync, BindingBuilder.bind(productsSync).to(products).with("products.sync"),
                products, productsSyncResponse, BindingBuilder.bind(productsSyncResponse).to(products).with("products.sync.response")
        );
    }



}
