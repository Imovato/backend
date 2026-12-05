package br.edu.unipampa.imovato.transacional.sender;

import br.edu.unipampa.imovato.transacional.dto.AccommodationStatusUpdateDto;
import br.edu.unipampa.imovato.transacional.entities.Accommodation;
import br.edu.unipampa.imovato.transacional.enums.StatusAccommodation;
import br.edu.unipampa.imovato.transacional.repository.AccommodationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import br.edu.unipampa.imovato.transacional.outbox.OutboxService;

@Component
public class AccommodationStatusSender {

    private final AccommodationRepository accommodationRepository;
    private final OutboxService outboxService;

    @Value("${crud.rabbitmq.exchanges.exchangeAccommodationStatus}")
    private String exchange;

    public AccommodationStatusSender(
            AccommodationRepository accommodationRepository,
            OutboxService outboxService) {
        this.accommodationRepository = accommodationRepository;
        this.outboxService = outboxService;
    }

    public void sendStatusUpdate(String accommodationId, StatusAccommodation status) {
        Accommodation accommodation = accommodationRepository.findByIdForUpdate(accommodationId).orElse(null);
        long version = accommodation == null ? System.currentTimeMillis() : accommodation.getStatusVersion() + 1;
        if (accommodation != null) {
            accommodation.setStatusVersion(version);
            accommodationRepository.save(accommodation);
        }
        AccommodationStatusUpdateDto dto = new AccommodationStatusUpdateDto(
                accommodationId,
                status == StatusAccommodation.AVAILABLE,
                version
        );
        outboxService.enqueue("ACCOMMODATION_STATUS_UPDATED", accommodationId, dto, exchange, "");
    }
}

