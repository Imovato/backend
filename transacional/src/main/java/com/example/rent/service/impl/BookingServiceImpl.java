package com.example.rent.service.impl;

import com.example.rent.config.security.SecurityUtil;
import com.example.rent.dto.BookingDto;
import com.example.rent.dto.ReservedPropertyDto;
import com.example.rent.dto.BookingInviteRequestDto;
import com.example.rent.dto.BookingInviteResponseDto;
import com.example.rent.dto.InvitePendingResponseDto;
import com.example.rent.dto.InviteRespondRequestDto;
import com.example.rent.dto.InviteRespondResponseDto;
import com.example.rent.entities.Accommodation;
import com.example.rent.entities.GuestBooking;
import com.example.rent.entities.Booking;
import com.example.rent.entities.User;
import com.example.rent.entities.BookingInvite;
import com.example.rent.enums.StatusAccommodation;
import com.example.rent.enums.StatusReservation;
import com.example.rent.enums.InviteStatus;
import com.example.rent.exceptions.AccommodationUnavailableException;
import com.example.rent.exceptions.BusinessException;
import com.example.rent.exceptions.ResourceNotFoundException;
import com.example.rent.exceptions.InviteBadRequestException;
import com.example.rent.exceptions.InviteNotFoundException;
import com.example.rent.exceptions.InviteConflictException;
import com.example.rent.mapper.AccommodationMapper;
import com.example.rent.mapper.BookingMapper;
import com.example.rent.repository.AccommodationRepository;
import com.example.rent.repository.BookingRepository;
import com.example.rent.repository.UserRepository;
import com.example.rent.repository.BookingInviteRepository;
import com.example.rent.repository.GuestBookingRepository;
import com.example.rent.service.BookingService;
import com.example.rent.service.UserService;
import com.example.rent.service.InviteService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Service
public class BookingServiceImpl implements BookingService {

    public static final int MIN_MONTHS = 1;
    public static final int MAX_MONTHS  = 12;
    public static final int DAYS_FOR_EXPIRES = 3;
    public static final String RENTAL_TIME_ERROR = "Período de locação inválido. Use um valor de 1 a 12 meses.";
    public static final String ACCOMMODATION_NOT_AVAILABLE = "O imóvel não está disponível para reserva.";
    public static final String USER_NOT_FOUND = "Usuário não encontrado";
    public static final String ACCOMMODATION_NOT_FOUND = "Imóvel não encontrado";
    public static final String NUMBER_OF_GUESTS_MSG = "Número de convidados : ";
    public static final String ACCOMMODATION_CAPACITY_MSG = "\n O número máximo de participantes dessa reserva é : ";
    public static final String BOOKING_NOT_FOUND_MSG = "Reserva não encontrada com o id: ";
    @Autowired
    AccommodationRepository accommodationRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    BookingRepository bookingRepository;

    @Autowired
    private final UserService userService;

    @Autowired
    AccommodationMapper accommodationMapper;

    @Autowired
    BookingInviteRepository bookingInviteRepository;

    @Autowired
    GuestBookingRepository guestBookingRepository;

    @Override
    @Transactional
    public Booking createBooking(BookingDto request) {
        validateRentalTime(request);
        var accommodation = findAccommodation(request);
        validateAccommodationCapacity(request, accommodation);
        verifyAccommodationStats(accommodation);
        var guests = findGuests(request);

        var guestsBooking = buildGuestsForBooking(guests);
        var booking = buildBooking(accommodation, request, guestsBooking);

        return bookingRepository.save(booking);
    }

    protected void validateRentalTime(BookingDto request) {
        Integer months = request.rentalMonths();
        if (months == null || months < MIN_MONTHS || months > MAX_MONTHS) {
            throw new BusinessException(RENTAL_TIME_ERROR);
        }

    }

    protected Accommodation findAccommodation(BookingDto request) {
        return accommodationRepository.findByIdForUpdate(request.accommodationId())
                .orElseThrow(() -> new ResourceNotFoundException(ACCOMMODATION_NOT_FOUND));
    }

    protected void verifyAccommodationStats(Accommodation accommodation) {
        if (accommodation.getStatus() != StatusAccommodation.AVAILABLE) {
            throw new AccommodationUnavailableException(ACCOMMODATION_NOT_AVAILABLE);
        }
    }

    protected Booking buildBooking(Accommodation accommodation, BookingDto request, List<GuestBooking> guests) {
        LocalDate initialDate = LocalDate.now().plusDays(6);
        LocalDate endDate = initialDate.plusMonths(request.rentalMonths());
        Booking booking = new Booking();
        booking.setAccommodation(accommodation);
        booking.setStatusReservation(StatusReservation.WAITING_PAYMENT);
        booking.setCreationDate(LocalDateTime.now());
        booking.setExpiresDate(LocalDateTime.now().plusDays(DAYS_FOR_EXPIRES));
        booking.setInitialDate(initialDate);
        booking.setEndDate(endDate);
        guests.forEach(e -> e.setReservation(booking));
        booking.setGuests(guests);
        accommodation.setStatus(StatusAccommodation.BOOKING);

        return booking;
    }

    protected List<User> findGuests(BookingDto request) {
        return request.guestIds().stream().map(id -> userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND))).toList();
    }

    protected List<GuestBooking> buildGuestsForBooking(List<User> guests) {
        return guests.stream().map(e -> {
            var guestBooking = new GuestBooking();
            guestBooking.setGuest(e);
            guestBooking.setPaid(false);
            return guestBooking;
        }).toList();
    }

    protected void validateAccommodationCapacity(BookingDto request, Accommodation accommodation) {
        if (request.guestIds().size() > accommodation.getGuestCapacity()) {
            throw new RuntimeException(NUMBER_OF_GUESTS_MSG + request.guestIds().size() +
                    ACCOMMODATION_CAPACITY_MSG + accommodation.getGuestCapacity());
        }
    }

    @Override
    public Booking getBookingById(Long id) throws Exception {
        return bookingRepository.findById(id).orElseThrow(() -> new Exception(BOOKING_NOT_FOUND_MSG + id));
    }

    @Override
    @Transactional
    public Booking cancelBooking(Long id) throws Exception {
        Booking booking = getBookingById(id);
        cancelAndRelease(booking);
        return booking;
    }

    @Override
    @Transactional
    public int cancelExpiredBookings() {
        List<Booking> expired = bookingRepository
                .findByStatusReservationAndExpiresDateBefore(StatusReservation.WAITING_PAYMENT, LocalDateTime.now());
        expired.forEach(this::cancelAndRelease);
        return expired.size();
    }

    private void cancelAndRelease(Booking booking) {
        if (booking.getStatusReservation() == StatusReservation.CANCELED) {
            return;
        }
        booking.setStatusReservation(StatusReservation.CANCELED);
        bookingRepository.save(booking);
        releaseAccommodation(booking.getAccommodation().getId());
    }

    private void releaseAccommodation(String accommodationId) {
        accommodationRepository.findByIdForUpdate(accommodationId)
                .filter(accommodation -> accommodation.getStatus() == StatusAccommodation.BOOKING
                        || accommodation.getStatus() == StatusAccommodation.RENTED)
                .ifPresent(accommodation -> {
                    accommodation.setStatus(StatusAccommodation.AVAILABLE);
                    accommodationRepository.save(accommodation);
                });
    }

    @Override
    public Booking updateBooking(Booking request) throws Exception {
        if (request.getId() == null) {
            throw new IllegalArgumentException("O ID da reserva não pode ser nulo!");
        }

        Booking existingBooking = bookingRepository.findById(request.getId())
                .orElseThrow(() -> new Exception("Reserva não encontrada com o id: " + request.getId()));

        if (request.getGuests() != null) {
            List<GuestBooking> existingGuests = getOrCreateGuests(existingBooking);
            existingGuests.clear();
            for (GuestBooking guestBooking : request.getGuests()) {
                guestBooking.setReservation(existingBooking);
                existingGuests.add(guestBooking);
            }
        }
        existingBooking.setStatusReservation(request.getStatusReservation());

        return bookingRepository.save(existingBooking);
    }

    @Override
    @Transactional
    public BookingDto payBooking(Long bookingId, String userId) throws Exception {
        Booking booking = getBookingById(bookingId);

        if (booking.getStatusReservation() == StatusReservation.CANCELED
                || booking.getStatusReservation() == StatusReservation.CONFIRMED) {
            throw new Exception("Não é possível pagar uma reserva que está cancelada ou já confirmada.");
        }

        Optional<User> user = userService.findById(userId);
        if (user.isEmpty()) {
            throw new Exception("Usuário não encontrado.");
        }

        List<GuestBooking> guestBookings = booking.getGuests();

        Optional<GuestBooking> matchingGuestBooking = guestBookings.stream()
                .filter(guestBooking -> guestBooking.getGuest().getId().equals(userId))
                .findFirst();

        if (matchingGuestBooking.isEmpty()) {
            throw new Exception("Usuário não está entre os convidados da reserva.");
        }

        GuestBooking guestBooking = matchingGuestBooking.get();

        if (guestBooking.isPaid()) {
            throw new Exception("Usuário já efetuou o pagamento.");
        }

        guestBooking.setPaid(true);
        guestBooking.setPaymentDate(LocalDateTime.now());

        boolean allGuestsPaid = booking.getGuests().stream().allMatch(GuestBooking::isPaid);
        if (booking.getGuests().size() == 1 || allGuestsPaid) {
            booking.setStatusReservation(StatusReservation.CONFIRMED);
        }

        Booking savedBooking = bookingRepository.save(booking);

        return BookingMapper.toDto(savedBooking);
    }

    @Override
    public List<ReservedPropertyDto> getReservedPropertiesByUser(String userId) throws Exception {
        if (!SecurityUtil.isOwnerOrAdmin(userId)) {
            throw new Exception("Acesso negado para consultar reservas de outro usuário.");
        }

        if (userService.findById(userId).isEmpty()) {
            throw new Exception(USER_NOT_FOUND);
        }

        return bookingRepository
                .findDistinctByGuests_Guest_IdAndStatusReservationNot(userId, StatusReservation.CANCELED)
                .stream()
                .map(booking -> BookingMapper.toReservedPropertyDto(
                        booking,
                        accommodationMapper.toResponse(booking.getAccommodation())
                ))
                .toList();
    }

    @Override
    @Transactional
    public BookingInviteResponseDto createBookingInvite(Long bookingId, BookingInviteRequestDto request) throws Exception {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new InviteNotFoundException("Reserva não encontrada"));

        if (!isColiving(booking.getAccommodation())) {
            throw new InviteBadRequestException("Reservas compartilhadas só são permitidas em imóveis do tipo coliving");
        }

        int capacity = booking.getAccommodation().getGuestCapacity();
        int currentGuests = booking.getGuests() == null ? 0 : booking.getGuests().size();
        boolean alreadyInBooking = booking.getGuests() != null
                && booking.getGuests().stream().anyMatch(guest -> guest.getGuest().getId().equals(request.guestId()));

        if (capacity > 0 && currentGuests + (alreadyInBooking ? 0 : 1) > capacity) {
            throw new InviteBadRequestException("Número máximo de participantes atingido para este imóvel");
        }

        User guest = userRepository.findById(request.guestId())
                .orElseThrow(() -> new InviteBadRequestException(USER_NOT_FOUND));

        if (!alreadyInBooking) {
            GuestBooking guestBooking = new GuestBooking();
            guestBooking.setGuest(guest);
            guestBooking.setPaid(false);
            guestBooking.setReservation(booking);

            List<GuestBooking> guests = getOrCreateGuests(booking);
            guests.add(guestBooking);
            bookingRepository.save(booking);
        }

        int totalGuests = booking.getGuests() == null ? 0 : booking.getGuests().size();
        BigDecimal shareAmount = calculateShareAmount(booking.getAccommodation(), totalGuests);

        BookingInvite invite = new BookingInvite();
        invite.setBooking(booking);
        invite.setGuest(guest);
        invite.setStatus(InviteStatus.PENDING);
        invite.setShareAmount(shareAmount);
        invite.setDeadline(LocalDateTime.now().plusDays(DAYS_FOR_EXPIRES));
        invite.setCreatedAt(LocalDateTime.now());

        BookingInvite savedInvite = bookingInviteRepository.save(invite);

        return new BookingInviteResponseDto(
                String.valueOf(savedInvite.getId()),
                String.valueOf(booking.getId()),
                guest.getId(),
                savedInvite.getStatus(),
                savedInvite.getShareAmount(),
                savedInvite.getDeadline()
        );
    }

    private boolean isColiving(Accommodation accommodation) {
        return accommodation != null && accommodation.isSharedHosting();
    }

    private BigDecimal calculateShareAmount(Accommodation accommodation, int totalGuests) {
        if (accommodation == null || accommodation.getPrice() == null || totalGuests <= 0) {
            return BigDecimal.ZERO;
        }
        return accommodation.getPrice()
                .divide(BigDecimal.valueOf(totalGuests), 2, RoundingMode.HALF_UP);
    }

    private List<GuestBooking> getOrCreateGuests(Booking booking) {
        if (booking.getGuests() == null) {
            booking.setGuests(new ArrayList<>());
        }
        return booking.getGuests();
    }

    @Override
    public long getGuestCountByReservationId(Long reservationId) throws Exception {
        getBookingById(reservationId);
        return guestBookingRepository.countByReservation_Id(reservationId);
    }
}

@Service
class InviteServiceImpl implements InviteService {

    private static final String DEFAULT_HOST_NAME = "Host não informado";

    private final BookingInviteRepository bookingInviteRepository;

    InviteServiceImpl(BookingInviteRepository bookingInviteRepository) {
        this.bookingInviteRepository = bookingInviteRepository;
    }

    @Override
    public InviteRespondResponseDto respondToInvite(Long inviteId, InviteRespondRequestDto request) {
        BookingInvite invite = bookingInviteRepository.findById(inviteId)
                .orElseThrow(() -> new InviteNotFoundException("Convite não encontrado"));

        if (invite.getStatus() != null && invite.getStatus() != InviteStatus.PENDING) {
            throw new InviteConflictException("Este convite já foi respondido");
        }

        InviteStatus action = request.action();
        if (action == null || action == InviteStatus.PENDING) {
            throw new InviteBadRequestException("Ação inválida para resposta do convite");
        }

        invite.setStatus(action);
        BookingInvite savedInvite = bookingInviteRepository.save(invite);

        return new InviteRespondResponseDto(String.valueOf(savedInvite.getId()), savedInvite.getStatus());
    }

    @Override
    public List<InvitePendingResponseDto> listPendingInvites() {
        String guestId = SecurityUtil.getAuthenticatedUserId();
        List<BookingInvite> invites = bookingInviteRepository.findByGuest_IdAndStatus(guestId, InviteStatus.PENDING);
        if (invites == null || invites.isEmpty()) {
            return Collections.emptyList();
        }
        return invites.stream().map(this::toPendingResponse).toList();
    }

    private InvitePendingResponseDto toPendingResponse(BookingInvite invite) {
        Booking booking = invite.getBooking();
        Accommodation accommodation = booking.getAccommodation();

        String propertyTitle = accommodation.getTitle() != null ? accommodation.getTitle() : "";
        String propertyAddress = formatAddress(accommodation);
        String hostName = DEFAULT_HOST_NAME;
        BigDecimal totalAmount = resolveTotalAmount(accommodation);
        Integer totalParticipants = booking.getGuests() == null ? 0 : booking.getGuests().size();
        LocalDateTime checkIn = booking.getInitialDate() != null ? booking.getInitialDate().atStartOfDay() : null;
        LocalDateTime checkOut = booking.getEndDate() != null ? booking.getEndDate().atStartOfDay() : null;

        return new InvitePendingResponseDto(
                String.valueOf(invite.getId()),
                String.valueOf(booking.getId()),
                propertyTitle,
                propertyAddress,
                hostName,
                invite.getShareAmount(),
                totalAmount,
                totalParticipants,
                checkIn,
                checkOut,
                invite.getDeadline(),
                invite.getStatus()
        );
    }

    private String formatAddress(Accommodation accommodation) {
        StringBuilder builder = new StringBuilder();
        if (accommodation.getAddress() != null) {
            builder.append(accommodation.getAddress());
        }
        if (!builder.isEmpty()) {
            builder.append(", ");
        }
        builder.append(accommodation.getStreetNumber());
        if (accommodation.getCity() != null) {
            builder.append(" - ").append(accommodation.getCity());
        }
        if (accommodation.getState() != null) {
            builder.append(" - ").append(accommodation.getState());
        }
        return builder.toString();
    }

    private BigDecimal resolveTotalAmount(Accommodation accommodation) {
        return accommodation.getPrice() != null ? accommodation.getPrice() : BigDecimal.ZERO;
    }
}
