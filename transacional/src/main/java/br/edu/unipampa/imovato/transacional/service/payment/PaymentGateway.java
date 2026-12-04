package br.edu.unipampa.imovato.transacional.service.payment;

import java.math.BigDecimal;

public interface PaymentGateway {
    PaymentResult charge(PaymentRequest request);

    record PaymentRequest(String bookingId, String userId, BigDecimal amount) {
    }

    record PaymentResult(String transactionId, String provider, PaymentStatus status) {
    }

    enum PaymentStatus {
        APPROVED,
        DECLINED
    }
}
