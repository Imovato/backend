package br.edu.unipampa.imovato.transacional.outbox;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface OutboxRepository extends JpaRepository<OutboxEvent, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from OutboxEvent e where "
            + "(e.status = br.edu.unipampa.imovato.transacional.outbox.OutboxStatus.PENDING "
            + "and e.nextAttemptAt <= :now) or "
            + "(e.status = br.edu.unipampa.imovato.transacional.outbox.OutboxStatus.PROCESSING "
            + "and e.lockedUntil <= :now) order by e.createdAt")
    List<OutboxEvent> claimable(LocalDateTime now, Pageable pageable);
}
