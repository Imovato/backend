package br.edu.unipampa.imovato.cadastral.sender;

import br.edu.unipampa.imovato.cadastral.dto.AccommodationMessageDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import br.edu.unipampa.imovato.cadastral.entities.Accommodation;
import br.edu.unipampa.imovato.cadastral.outbox.OutboxService;

@Component
public class AccommodationSender {
	
	@Value("${crud.rabbitmq.exchanges.exchangeAccommodations}")
	String exchange;

	private final OutboxService outboxService;

	public AccommodationSender(OutboxService outboxService) {
		this.outboxService = outboxService;
	}
	
	public void sendMessage(Accommodation accommodation) {
		outboxService.enqueue("ACCOMMODATION_UPDATED", accommodation.getId(), accommodation, exchange, "");
	}
	
}
