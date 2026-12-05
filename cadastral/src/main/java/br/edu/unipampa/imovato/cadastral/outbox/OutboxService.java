package br.edu.unipampa.imovato.cadastral.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class OutboxService {
    private final OutboxRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public void enqueue(String eventType, String aggregateId, Object payload,
                         String exchangeName, String routingKey) {
        try {
            repository.save(new OutboxEvent(eventType, aggregateId,
                    objectMapper.writeValueAsString(payload), exchangeName, routingKey));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize outbox event", exception);
        }
    }

    @Transactional
    public java.util.List<OutboxEvent> claimBatch(int size) {
        var events = repository.claimable(LocalDateTime.now(),
                org.springframework.data.domain.PageRequest.of(0, size));
        LocalDateTime lockUntil = LocalDateTime.now().plusMinutes(2);
        events.forEach(event -> {
            event.setStatus(OutboxStatus.PROCESSING);
            event.setLockedUntil(lockUntil);
            event.setAttempts(event.getAttempts() + 1);
        });
        return events;
    }

    @Transactional
    public void markSent(java.util.UUID id) {
        repository.findById(id).ifPresent(event -> {
            event.setStatus(OutboxStatus.SENT);
            event.setLockedUntil(null);
            event.setLastError(null);
        });
    }

    @Transactional
    public void markFailed(java.util.UUID id, Exception exception) {
        repository.findById(id).ifPresent(event -> {
            event.setStatus(OutboxStatus.FAILED);
            event.setNextAttemptAt(LocalDateTime.now().plusSeconds(
                    Math.min(300, 1L << Math.min(event.getAttempts(), 8))));
            event.setLockedUntil(null);
            event.setLastError(exception.getMessage());
            event.setStatus(OutboxStatus.PENDING);
        });
    }
}
