package br.edu.unipampa.imovato.transacional.receiver;


import br.edu.unipampa.imovato.transacional.dto.AccommodationDto;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import br.edu.unipampa.imovato.transacional.entities.Accommodation;
import br.edu.unipampa.imovato.transacional.repository.AccommodationRepository;


@Component
public class AccommodationReceiver {
	
	private final AccommodationRepository accommodationRepository;
	
	public AccommodationReceiver(AccommodationRepository accommodationRepository) {
		this.accommodationRepository = accommodationRepository;
	}
	
	@RabbitListener(queues = {"${crud.rabbitmq.queues.accommodationQueue}"})
	public void receive(@Payload AccommodationDto dto) {
		Accommodation accommodation = new Accommodation();
		accommodation.setId(dto.id());
		accommodation.setPrice(dto.price());
		accommodation.setStatus(dto.stats());
		accommodation.setGuestCapacity(dto.maxOccupancy());
		accommodationRepository.save(accommodation);
	}
}
