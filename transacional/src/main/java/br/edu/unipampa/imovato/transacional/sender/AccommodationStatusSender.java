package br.edu.unipampa.imovato.transacional.sender;

import br.edu.unipampa.imovato.transacional.dto.AccommodationStatusUpdateDto;
import br.edu.unipampa.imovato.transacional.enums.StatusAccommodation;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AccommodationStatusSender {

    private final RabbitTemplate rabbitTemplate;

    @Value("${crud.rabbitmq.exchanges.exchangeAccommodationStatus}")
    private String exchange;

    public AccommodationStatusSender(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendStatusUpdate(String accommodationId, StatusAccommodation status) {
        AccommodationStatusUpdateDto dto = new AccommodationStatusUpdateDto(
                accommodationId,
                status == StatusAccommodation.AVAILABLE,
                System.currentTimeMillis()
        );
        rabbitTemplate.convertAndSend(exchange, "", dto);
    }
}

