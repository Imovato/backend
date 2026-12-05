package br.edu.unipampa.imovato.cadastral.sender;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import br.edu.unipampa.imovato.cadastral.entities.User;
import br.edu.unipampa.imovato.cadastral.outbox.OutboxService;

@Component
public class UserSender {

	@Value("${crud.rabbitmq.exchanges.exchangeUsers}")
	String exchange;

	private final OutboxService outboxService;

	public UserSender(OutboxService outboxService) {
		this.outboxService = outboxService;
	}

	public void sendMessage(User user) {
		outboxService.enqueue("USER_UPDATED", user.getId(), user, exchange, "");
	}

}
