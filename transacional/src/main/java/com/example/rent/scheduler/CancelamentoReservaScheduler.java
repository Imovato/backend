package com.example.rent.scheduler;

import com.example.rent.service.BookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Log4j2
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "reserva.cancelamento.habilitado", havingValue = "true", matchIfMissing = true)
public class CancelamentoReservaScheduler {

    private final BookingService bookingService;

    @Scheduled(
            fixedDelayString = "${reserva.cancelamento.intervalo-ms:60000}",
            initialDelayString = "${reserva.cancelamento.atraso-inicial-ms:60000}")
    public void cancelarReservasExpiradasPorFaltaDePagamentoNoPeriodo() {
        int canceladas = bookingService.cancelExpiredBookings();
        if (canceladas > 0) {
            log.info("{} reservas canceladas por falta de pagamento", canceladas);
        }
    }
}
