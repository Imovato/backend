package com.example.rent.scheduler;

import com.example.rent.service.BookingService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.scheduling.annotation.Scheduled;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CancelamentoReservaSchedulerTeste {

    private static final String METODO = "cancelarReservasExpiradasPorFaltaDePagamentoNoPeriodo";

    @Test
    void deveDelegarAoServicoOCancelamentoDasReservasExpiradas() {
        BookingService servico = Mockito.mock(BookingService.class);
        when(servico.cancelExpiredBookings()).thenReturn(3);
        new CancelamentoReservaScheduler(servico).cancelarReservasExpiradasPorFaltaDePagamentoNoPeriodo();
        verify(servico).cancelExpiredBookings();
    }

    @Test
    void deveTerGatilhoAgendadoConfiguravelPorPropriedade() throws Exception {
        Scheduled agendamento = CancelamentoReservaScheduler.class.getMethod(METODO).getAnnotation(Scheduled.class);
        assertThat(agendamento).isNotNull();
        assertThat(agendamento.fixedDelayString()).contains("reserva.cancelamento.intervalo-ms");
        assertThat(agendamento.initialDelayString()).contains("reserva.cancelamento.atraso-inicial-ms");
    }
}
