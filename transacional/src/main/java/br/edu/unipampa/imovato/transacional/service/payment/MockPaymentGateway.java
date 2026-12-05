package br.edu.unipampa.imovato.transacional.service.payment;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class MockPaymentGateway implements PaymentGateway {
    @Override
    public PaymentResult charge(PaymentRequest request) {
        return new PaymentResult(
                "mock_" + UUID.randomUUID(),
                "mock",
                PaymentStatus.APPROVED
        );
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
