package com.example.cds.config;

import jakarta.annotation.PostConstruct;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String CDS_GAME_QUEUE  = "cds.game.events";
    public static final String CDS_ROUND_QUEUE = "cds.round.events";

    @Value("${rabbitmq.notification.exchange}")
    private String notificationExchangeName;

    @PostConstruct
    public void init() {
        System.out.println(">>> CDS RabbitConfig LOADED <<<");
    }

    @Bean
    public TopicExchange notificationExchange() {
        return new TopicExchange(notificationExchangeName, true, false);
    }

    @Bean
    public Queue cdsGameQueue() {
        return QueueBuilder.durable(CDS_GAME_QUEUE).build();
    }

    @Bean
    public Queue cdsRoundQueue() {
        return QueueBuilder.durable(CDS_ROUND_QUEUE).build();
    }

    @Bean
    public Binding bindGameQueueToExchange(Queue cdsGameQueue, TopicExchange notificationExchange) {
        // matches "game.move", "game.move.*", etc
        return BindingBuilder.bind(cdsGameQueue).to(notificationExchange).with("game.#");
    }

    @Bean
    public Binding bindRoundQueueToExchange(Queue cdsRoundQueue, TopicExchange notificationExchange) {
        // matches "round.start", "round.*"
        return BindingBuilder.bind(cdsRoundQueue).to(notificationExchange).with("round.#");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(
            ConnectionFactory connectionFactory,
            MessageConverter jsonMessageConverter
    ) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }
}
