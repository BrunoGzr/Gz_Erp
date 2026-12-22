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

        Queue productsSyncShopee = QueueBuilder.durable("products.sync.shopee").build();
        Queue productsSyncShopeeCount = QueueBuilder.durable("products.sync.shopee.count").build();
        Queue productsSyncShopeeCountRetry = QueueBuilder.durable("products.sync.shopee.count.retry").build();
        Queue productsSyncShopeePage = QueueBuilder.durable("products.sync.shopee.page").build();
        Queue productsSyncShopeePageRetry = QueueBuilder.durable("products.sync.shopee.page.retry").build();
        Queue productsSyncShopeeResult = QueueBuilder.durable("products.sync.shopee.result").build();
        Queue productsSyncShopeeFailed = QueueBuilder.durable("products.sync.shopee.failed").build();







        return new Declarables(
                products, productsSyncShopee, BindingBuilder.bind(productsSyncShopee).to(products).with("products.sync.shopee"),
                products, productsSyncShopeeCount, BindingBuilder.bind(productsSyncShopeeCount).to(products).with("products.sync.shopee.count"),
                products, productsSyncShopeeCountRetry, BindingBuilder.bind(productsSyncShopeeCountRetry).to(products).with("products.sync.shopee.count.retry"),
                products, productsSyncShopeePage, BindingBuilder.bind(productsSyncShopeePage).to(products).with("products.sync.shopee.page"),
                products, productsSyncShopeePageRetry, BindingBuilder.bind(productsSyncShopeePageRetry).to(products).with("products.sync.shopee.page.retry"),
                products, productsSyncShopeeResult, BindingBuilder.bind(productsSyncShopeeResult).to(products).with("products.sync.shopee.result"),
                products, productsSyncShopeeFailed, BindingBuilder.bind(productsSyncShopeeFailed).to(products).with("products.sync.shopee.failed")




        );
    }



}
