package br.edu.unipampa.imovato.transacional.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class OutboxPublisher {
    private final OutboxService outboxService;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public OutboxPublisher(OutboxService outboxService, RabbitTemplate rabbitTemplate,
                           ObjectMapper objectMapper) {
        this.outboxService = outboxService;
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelayString = "${outbox.publish-delay-ms:1000}")
    public void publishPending() {
        for (OutboxEvent event : outboxService.claimBatch(50)) {
            try {
                CorrelationData correlation = new CorrelationData(event.getId().toString());
                Object payload = objectMapper.readTree(event.getPayload());
                rabbitTemplate.convertAndSend(event.getExchangeName(), event.getRoutingKey(), payload,
                        correlation);
                var confirmation = correlation.getFuture().get(10, TimeUnit.SECONDS);
                if (!confirmation.isAck()) {
                    throw new IllegalStateException(confirmation.getReason());
                }
                outboxService.markSent(event.getId());
            } catch (Exception exception) {
                outboxService.markFailed(event.getId(), exception);
            }
        }
    }
}
