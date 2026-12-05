package br.edu.unipampa.imovato.transacional.service.impl;

import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.config.security.SecurityUtil;
import br.edu.unipampa.imovato.transacional.repository.BookingRepository;
import br.edu.unipampa.imovato.transacional.repository.GuestBookingRepository;
import br.edu.unipampa.imovato.transacional.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplGuestCountTest {

    @Test
    void getGuestCountByReservationIdReturnsCount() throws Exception {
        UserService userService = Mockito.mock(UserService.class);
        BookingRepository bookingRepository = Mockito.mock(BookingRepository.class);
        GuestBookingRepository guestBookingRepository = Mockito.mock(GuestBookingRepository.class);
        BookingServiceImpl service = new BookingServiceImpl(
                null, null, bookingRepository, userService,
                null, null, null, guestBookingRepository);

        Booking booking = new Booking();
        booking.setId(15L);

        when(bookingRepository.findById(15L)).thenReturn(Optional.of(booking));
        when(guestBookingRepository.countByReservation_Id(15L)).thenReturn(2L);

        long count;
        try (var security = Mockito.mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::isAuthenticatedAdmin).thenReturn(true);
            count = service.getGuestCountByReservationId(15L);
        }

        assertThat(count).isEqualTo(2L);
    }
}

