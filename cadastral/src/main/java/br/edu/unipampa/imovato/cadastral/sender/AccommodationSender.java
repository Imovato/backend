package br.edu.unipampa.imovato.cadastral.sender;

import br.edu.unipampa.imovato.cadastral.dto.AccommodationMessageDTO;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import br.edu.unipampa.imovato.cadastral.entities.Accommodation;

@Component
public class AccommodationSender {
	
	@Value("${crud.rabbitmq.exchanges.exchangeAccommodations}")
	String exchange;

	public RabbitTemplate rabbitTemplate;

	@Autowired
	public AccommodationSender(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}
	
	public void sendMessage(Accommodation accommodation) {
		AccommodationMessageDTO dto = new AccommodationMessageDTO();
		BeanUtils.copyProperties(accommodation, dto);
		rabbitTemplate.convertAndSend(exchange, "", accommodation);
	}
	
}
