package br.edu.unipampa.imovato.transacional.service.payment;

import java.math.BigDecimal;

public interface PaymentGateway {
    PaymentResult charge(PaymentRequest request);

    default RefundResult refund(RefundRequest request) {
        return new RefundResult("refund_" + request.transactionId(), "mock", PaymentStatus.APPROVED);
    }

    record PaymentRequest(String bookingId, String userId, BigDecimal amount) {
    }

    record RefundRequest(String transactionId, String bookingId, String userId, BigDecimal amount) {
    }

    record PaymentResult(String transactionId, String provider, PaymentStatus status) {
    }

    record RefundResult(String transactionId, String provider, PaymentStatus status) {
    }

    enum PaymentStatus {
        APPROVED,
        DECLINED
    }
}
