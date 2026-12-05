package br.edu.unipampa.imovato.transacional.resources;

import br.edu.unipampa.imovato.transacional.dto.BookingDto;
import br.edu.unipampa.imovato.transacional.dto.BookingInviteRequestDto;
import br.edu.unipampa.imovato.transacional.dto.BookingInviteResponseDto;
import br.edu.unipampa.imovato.transacional.dto.ReservedPropertyDto;
import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.mapper.BookingMapper;
import br.edu.unipampa.imovato.transacional.response.RentResponse;
import br.edu.unipampa.imovato.transacional.service.BookingService;
import br.edu.unipampa.imovato.transacional.service.RentService;
import br.edu.unipampa.imovato.transacional.dto.InviteRespondRequestDto;
import br.edu.unipampa.imovato.transacional.dto.InviteRespondResponseDto;
import br.edu.unipampa.imovato.transacional.service.InviteService;
import br.edu.unipampa.imovato.transacional.config.security.UserDetailsImpl;
import br.edu.unipampa.imovato.transacional.dto.InvitePendingResponseDto;
import br.edu.unipampa.imovato.transacional.dto.GuestCountResponseDto;
import br.edu.unipampa.imovato.transacional.dto.AdminBookingDetailDto;
import br.edu.unipampa.imovato.transacional.dto.AdminBookingFilter;
import br.edu.unipampa.imovato.transacional.dto.AdminBookingSummaryDto;
import br.edu.unipampa.imovato.transacional.dto.BookingCancellationResponseDto;
import br.edu.unipampa.imovato.transacional.enums.StatusReservation;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/bookings")
public class BookingResource {

    private final BookingService bookingService;
    private final RentService rentService;

    public BookingResource(BookingService bookingService, RentService rentService) {
        this.bookingService = bookingService;
        this.rentService = rentService;
    }

    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @GetMapping("/admin")
    @Operation(summary = "Lista reservas para administração")
    public ResponseEntity<Page<AdminBookingSummaryDto>> getAdminBookings(
            @RequestParam(required = false) StatusReservation status,
            @RequestParam(required = false) String accommodationId,
            @RequestParam(required = false) String ownerId,
            @RequestParam(required = false) LocalDate startDateFrom,
            @RequestParam(required = false) LocalDate startDateTo,
            @RequestParam(required = false) LocalDate endDateFrom,
            @RequestParam(required = false) LocalDate endDateTo,
            @PageableDefault(page = 0, size = 20, sort = "creationDate", direction = Sort.Direction.DESC)
            Pageable pageable) {
        AdminBookingFilter filter = new AdminBookingFilter(
                status, accommodationId, ownerId,
                startDateFrom, startDateTo, endDateFrom, endDateTo);
        return ResponseEntity.ok(bookingService.findForAdministration(filter, pageable));
    }

    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @GetMapping("/admin/{id}")
    @Operation(summary = "Consulta uma reserva para administração")
    public ResponseEntity<AdminBookingDetailDto> getAdminBooking(@PathVariable Long id) throws Exception {
        return ResponseEntity.ok(bookingService.getForAdministration(id));
    }

    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @PatchMapping("/admin/{id}/cancel")
    @Operation(summary = "Cancela uma reserva como administrador")
    public ResponseEntity<AdminBookingDetailDto> cancelAdminBooking(@PathVariable Long id) throws Exception {
        bookingService.cancelBooking(id);
        return ResponseEntity.ok(bookingService.getForAdministration(id));
    }



    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'GUEST')")
    @PostMapping
    @Operation(summary = "Cria uma reserva para uma propriedade existente")
    public ResponseEntity<Booking> createBooking(@RequestBody BookingDto request, Authentication authentication) {
        UserDetailsImpl principal = (UserDetailsImpl) authentication.getPrincipal();
        Booking response = bookingService.createBooking(request, principal.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'GUEST')")
    @PostMapping("/checkin/{idBooking}")
    @Operation(summary = "Faz checkin em uma reserva existente")
    public ResponseEntity<RentResponse> checkin(@PathVariable @Valid Long idBooking) {
        return new ResponseEntity<>(rentService.processCheckin(idBooking), HttpStatus.CREATED);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'GUEST')")
    @GetMapping("/user/{userId}")
    @Operation(summary = "Lista propriedades reservadas por um usuário")
    public ResponseEntity<List<ReservedPropertyDto>> getReservedPropertiesByUser(@PathVariable String userId) throws Exception {
        List<ReservedPropertyDto> reservedProperties = bookingService.getReservedPropertiesByUser(userId);
        return ResponseEntity.ok(reservedProperties);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'GUEST', 'HOST')")
    @Operation(summary = "Consulta uma reserva existente")
    @GetMapping("/{id}")
    public ResponseEntity<BookingDto> getBookingById(@PathVariable Long id) throws Exception {
        Booking booking = bookingService.getBookingById(id);

        return ResponseEntity.ok(BookingMapper.toDto(booking));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'GUEST', 'HOST')")
    @Operation(summary = "Cancela uma reserva existente")
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<BookingCancellationResponseDto> cancelBookingById(@PathVariable Long id) throws Exception {
        Booking booking = bookingService.cancelBooking(id);
        return ResponseEntity.ok(new BookingCancellationResponseDto(
                booking.getId(), booking.getStatusReservation()));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'GUEST')")
    @PatchMapping("/{id}/pay")
    @Operation(summary = "Realiza o pagamento de uma reserva")
    public ResponseEntity<BookingDto> payBooking(@PathVariable Long id, Authentication authentication) throws Exception {
        UserDetailsImpl principal = (UserDetailsImpl) authentication.getPrincipal();
        BookingDto bookingDto = bookingService.payBooking(id, principal.getUserId());
        return ResponseEntity.ok(bookingDto);
    }

    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @PostMapping("/forcar/cancelamento/{idReserva}")
    public ResponseEntity<String> forceCancellation(@PathVariable("idReserva") Long reservationId) throws Exception {
		Booking booking = bookingService.cancelBooking(reservationId);
		return ResponseEntity.ok("Booking " + booking.getId() + " cancellation status: "
				+ booking.getStatusReservation());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'GUEST')")
    @PostMapping("/{bookingId}/invites")
    @Operation(summary = "Cria um convite para uma reserva existente")
    public ResponseEntity<BookingInviteResponseDto> createInvite(
            @PathVariable Long bookingId,
            @RequestBody @Valid BookingInviteRequestDto request) throws Exception {
        BookingInviteResponseDto response = bookingService.createBookingInvite(bookingId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'GUEST', 'HOST')")
    @GetMapping("/{bookingId}/invites")
    @Operation(summary = "Lista os convites de uma reserva")
    public ResponseEntity<List<BookingInviteResponseDto>> getInvites(
            @PathVariable Long bookingId) throws Exception {
        return ResponseEntity.ok(bookingService.getBookingInvites(bookingId));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'GUEST', 'HOST')")
    @GetMapping("/{id}/guests/count")
    @Operation(summary = "Retorna a quantidade de convidados de uma reserva")
    public ResponseEntity<GuestCountResponseDto> getGuestCount(@PathVariable Long id) throws Exception {
        long count = bookingService.getGuestCountByReservationId(id);
        return ResponseEntity.ok(new GuestCountResponseDto(String.valueOf(id), count));
    }
}

@RestController
@RequestMapping("/invites")
class InviteResource {

    private final InviteService inviteService;

    InviteResource(InviteService inviteService) {
        this.inviteService = inviteService;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'GUEST', 'HOST')")
    @PatchMapping("/{inviteId}/respond")
    @Operation(summary = "Responde a um convite de reserva")
    public ResponseEntity<InviteRespondResponseDto> respondToInvite(
            @PathVariable Long inviteId,
            @RequestBody @Valid InviteRespondRequestDto request) {
        InviteRespondResponseDto response = inviteService.respondToInvite(inviteId, request);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'GUEST', 'HOST')")
    @GetMapping("/pending")
    @Operation(summary = "Lista convites pendentes do usuário logado")
    public ResponseEntity<List<InvitePendingResponseDto>> listPendingInvites() {
        return ResponseEntity.ok(inviteService.listPendingInvites());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'GUEST', 'HOST')")
    @DeleteMapping("/{inviteId}")
    @Operation(summary = "Cancela um convite ou remove o próprio participante")
    public ResponseEntity<Void> cancelInvite(@PathVariable Long inviteId) {
        inviteService.cancelInvite(inviteId);
        return ResponseEntity.noContent().build();
    }

}
