package br.edu.unipampa.imovato.transacional.entities;

import br.edu.unipampa.imovato.transacional.enums.InviteStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_booking_invite_booking_guest", columnNames = {"booking_id", "guest_id"}))
public class BookingInvite {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Booking booking;

    @ManyToOne
    private User guest;

    @Enumerated(EnumType.STRING)
    private InviteStatus status;

    @Column(precision = 12, scale = 2)
    private BigDecimal shareAmount;

    private LocalDateTime deadline;

    private LocalDateTime createdAt;
}

