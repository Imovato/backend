package br.edu.unipampa.imovato.transacional.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
public class GuestBooking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private User guest;

    @ManyToOne
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @JsonBackReference
    private Booking reservation;

    private boolean isPaid;
    private LocalDateTime paymentDate;
    private String paymentTransactionId;
    private String paymentProvider;
    private Double paymentAmount;
    private LocalDateTime refundDate;
    private String refundTransactionId;
    private String refundProvider;
    private Double refundAmount;

}
