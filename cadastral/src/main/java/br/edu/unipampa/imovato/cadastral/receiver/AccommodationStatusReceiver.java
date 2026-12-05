package br.edu.unipampa.imovato.cadastral.receiver;

import br.edu.unipampa.imovato.cadastral.dto.AccommodationStatusUpdateDto;
import br.edu.unipampa.imovato.cadastral.entities.Accommodation;
import br.edu.unipampa.imovato.cadastral.enums.AccommodationStats;
import br.edu.unipampa.imovato.cadastral.repository.AccommodationRepository;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AccommodationStatusReceiver {

    private final AccommodationRepository accommodationRepository;

    public AccommodationStatusReceiver(AccommodationRepository accommodationRepository) {
        this.accommodationRepository = accommodationRepository;
    }

    @RabbitListener(queues = {"${crud.rabbitmq.queues.accommodationStatusQueue}"})
    public void receive(@Payload AccommodationStatusUpdateDto dto) {
        Optional<Accommodation> accommodationOptional = accommodationRepository.findById(dto.id());
        if (accommodationOptional.isEmpty()) {
            return;
        }

        Accommodation accommodation = accommodationOptional.get();
        if (accommodation.isAdministrativelyUnavailable() && dto.available()) {
            return;
        }
        long currentVersion = accommodation.getStatusVersion() == null
                ? 0L : accommodation.getStatusVersion();
        if (dto.version() <= currentVersion) {
            return;
        }
        accommodation.setStats(dto.available()
                ? AccommodationStats.AVAILABLE
                : AccommodationStats.UNAVAILABLE);
        accommodation.setStatusVersion(dto.version());
        accommodationRepository.save(accommodation);
    }
}

