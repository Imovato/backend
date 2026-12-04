package br.edu.unipampa.imovato.cadastral.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitAccommodationStatusConfig {

    @Value("${crud.rabbitmq.exchanges.exchangeAccommodationStatus}")
    private String exchangeAccommodationStatus;

    @Value("${crud.rabbitmq.queues.accommodationStatusQueue}")
    private String accommodationStatusQueue;

    @Bean
    public FanoutExchange accommodationStatusExchange() {
        return new FanoutExchange(exchangeAccommodationStatus, true, false);
    }

    @Bean
    public Queue accommodationStatusQueue() {
        return new Queue(accommodationStatusQueue, true);
    }

    @Bean
    public Binding bindingAccommodationStatusQueue() {
        return BindingBuilder.bind(accommodationStatusQueue()).to(accommodationStatusExchange());
    }
}

