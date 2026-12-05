package br.edu.unipampa.imovato.transacional.outbox;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "outbox_events")
@Getter
@Setter
@NoArgsConstructor
public class OutboxEvent {
    @Id
    private UUID id;
    private String eventType;
    private String aggregateId;
    @Column(columnDefinition = "text", nullable = false)
    private String payload;
    private String exchangeName;
    private String routingKey;
    @Enumerated(EnumType.STRING)
    private OutboxStatus status;
    private int attempts;
    private LocalDateTime nextAttemptAt;
    private LocalDateTime lockedUntil;
    private LocalDateTime createdAt;
    @Column(columnDefinition = "text")
    private String lastError;

    public OutboxEvent(String eventType, String aggregateId, String payload,
                       String exchangeName, String routingKey) {
        this.id = UUID.randomUUID();
        this.eventType = eventType;
        this.aggregateId = aggregateId;
        this.payload = payload;
        this.exchangeName = exchangeName;
        this.routingKey = routingKey;
        this.status = OutboxStatus.PENDING;
        this.nextAttemptAt = LocalDateTime.now();
        this.createdAt = LocalDateTime.now();
    }
}
