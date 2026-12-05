package br.edu.unipampa.imovato.transacional.service.payment;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.UUID;

@Component
public class MockPaymentGateway implements PaymentGateway {
    private final ConcurrentMap<String, PaymentResult> charges = new ConcurrentHashMap<>();

    @Override
    public PaymentResult charge(PaymentRequest request) {
        return charges.computeIfAbsent(request.idempotencyKey(), key -> new PaymentResult(
                "mock_" + UUID.randomUUID(), "mock", PaymentStatus.APPROVED));
    }

    @Override
    public RefundResult refund(RefundRequest request) {
        return new RefundResult(
                "mock_refund_" + UUID.randomUUID(),
                "mock",
                PaymentStatus.APPROVED
        );
    }
}
