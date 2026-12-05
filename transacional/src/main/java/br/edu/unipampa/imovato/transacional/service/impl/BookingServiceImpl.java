package br.edu.unipampa.imovato.transacional.service.impl;

import br.edu.unipampa.imovato.transacional.client.AccommodationClient;
import br.edu.unipampa.imovato.transacional.config.security.SecurityUtil;
import br.edu.unipampa.imovato.transacional.dto.BookingDto;
import br.edu.unipampa.imovato.transacional.dto.ReservedPropertyDto;
import br.edu.unipampa.imovato.transacional.dto.BookingInviteRequestDto;
import br.edu.unipampa.imovato.transacional.dto.BookingInviteResponseDto;
import br.edu.unipampa.imovato.transacional.dto.AccommodationDetailsDto;
import br.edu.unipampa.imovato.transacional.dto.InvitePendingResponseDto;
import br.edu.unipampa.imovato.transacional.dto.InviteRespondRequestDto;
import br.edu.unipampa.imovato.transacional.dto.InviteRespondResponseDto;
import br.edu.unipampa.imovato.transacional.dto.AdminBookingDetailDto;
import br.edu.unipampa.imovato.transacional.dto.AdminBookingFilter;
import br.edu.unipampa.imovato.transacional.dto.AdminBookingGuestDto;
import br.edu.unipampa.imovato.transacional.dto.AdminBookingSummaryDto;
import br.edu.unipampa.imovato.transacional.entities.Accommodation;
import br.edu.unipampa.imovato.transacional.entities.GuestBooking;
import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.entities.User;
import br.edu.unipampa.imovato.transacional.entities.BookingInvite;
import br.edu.unipampa.imovato.transacional.enums.StatusAccommodation;
import br.edu.unipampa.imovato.transacional.enums.StatusReservation;
import br.edu.unipampa.imovato.transacional.enums.InviteStatus;
import br.edu.unipampa.imovato.transacional.enums.UserStats;
import br.edu.unipampa.imovato.transacional.exceptions.BusinessException;
import br.edu.unipampa.imovato.transacional.exceptions.InviteBadRequestException;
import br.edu.unipampa.imovato.transacional.exceptions.InviteNotFoundException;
import br.edu.unipampa.imovato.transacional.exceptions.InviteConflictException;
import br.edu.unipampa.imovato.transacional.exceptions.InviteForbiddenException;
import br.edu.unipampa.imovato.transacional.exceptions.BookingConflictException;
import br.edu.unipampa.imovato.transacional.exceptions.BookingForbiddenException;
import br.edu.unipampa.imovato.transacional.mapper.BookingMapper;
import br.edu.unipampa.imovato.transacional.repository.AccommodationRepository;
import br.edu.unipampa.imovato.transacional.repository.BookingRepository;
import br.edu.unipampa.imovato.transacional.repository.UserRepository;
import br.edu.unipampa.imovato.transacional.repository.BookingInviteRepository;
import br.edu.unipampa.imovato.transacional.repository.GuestBookingRepository;
import br.edu.unipampa.imovato.transacional.service.BookingService;
import br.edu.unipampa.imovato.transacional.service.UserService;
import br.edu.unipampa.imovato.transacional.service.InviteService;
import br.edu.unipampa.imovato.transacional.service.payment.PaymentGateway;
import br.edu.unipampa.imovato.transacional.service.payment.PaymentGateway.PaymentStatus;
import br.edu.unipampa.imovato.transacional.sender.AccommodationStatusSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import jakarta.persistence.criteria.Predicate;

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
    final AccommodationRepository accommodationRepository;
    final UserRepository userRepository;
    BookingRepository bookingRepository;
    final UserService userService;
    AccommodationClient accommodationClient;
    final AccommodationStatusSender accommodationStatusSender;
    BookingInviteRepository bookingInviteRepository;
    GuestBookingRepository guestBookingRepository;
    private final PaymentGateway paymentGateway;
    private final RefundService refundService;

    @Autowired
    public BookingServiceImpl(
            AccommodationRepository accommodationRepository,
            UserRepository userRepository,
            BookingRepository bookingRepository,
            UserService userService,
            AccommodationClient accommodationClient,
            AccommodationStatusSender accommodationStatusSender,
            BookingInviteRepository bookingInviteRepository,
            GuestBookingRepository guestBookingRepository,
            PaymentGateway paymentGateway,
            RefundService refundService) {
        this.accommodationRepository = accommodationRepository;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.userService = userService;
        this.accommodationClient = accommodationClient;
        this.accommodationStatusSender = accommodationStatusSender;
        this.bookingInviteRepository = bookingInviteRepository;
        this.guestBookingRepository = guestBookingRepository;
        this.paymentGateway = paymentGateway;
        this.refundService = refundService;
    }

    public BookingServiceImpl(
            AccommodationRepository accommodationRepository,
            UserRepository userRepository,
            BookingRepository bookingRepository,
            UserService userService,
            AccommodationClient accommodationClient,
            AccommodationStatusSender accommodationStatusSender,
            BookingInviteRepository bookingInviteRepository,
            GuestBookingRepository guestBookingRepository,
            PaymentGateway paymentGateway) {
        this(accommodationRepository, userRepository, bookingRepository, userService,
                accommodationClient, accommodationStatusSender, bookingInviteRepository,
                guestBookingRepository, paymentGateway, null);
    }

    public BookingServiceImpl(
            AccommodationRepository accommodationRepository,
            UserRepository userRepository,
            BookingRepository bookingRepository,
            UserService userService,
            AccommodationClient accommodationClient,
            AccommodationStatusSender accommodationStatusSender,
            BookingInviteRepository bookingInviteRepository,
            GuestBookingRepository guestBookingRepository) {
        this(accommodationRepository, userRepository, bookingRepository, userService,
                accommodationClient, accommodationStatusSender, bookingInviteRepository,
                guestBookingRepository, request -> new PaymentGateway.PaymentResult(
                        "mock_" + java.util.UUID.randomUUID(), "mock", PaymentStatus.APPROVED), null);
    }

    @Override
    public Booking createBooking(BookingDto request) {
        String ownerId = request.guestIds() == null || request.guestIds().isEmpty()
                ? null : request.guestIds().getFirst();
        return createBooking(request, ownerId);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdminBookingSummaryDto> findForAdministration(AdminBookingFilter filter, Pageable pageable) {
        Specification<Booking> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.status() != null) {
                predicates.add(builder.equal(root.get("statusReservation"), filter.status()));
            }
            if (filter.accommodationId() != null && !filter.accommodationId().isBlank()) {
                predicates.add(builder.equal(root.get("accommodation").get("id"), filter.accommodationId().trim()));
            }
            if (filter.ownerId() != null && !filter.ownerId().isBlank()) {
                predicates.add(builder.equal(root.get("ownerId"), filter.ownerId().trim()));
            }
            if (filter.startDateFrom() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("initialDate"), filter.startDateFrom()));
            }
            if (filter.startDateTo() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("initialDate"), filter.startDateTo()));
            }
            if (filter.endDateFrom() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("endDate"), filter.endDateFrom()));
            }
            if (filter.endDateTo() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("endDate"), filter.endDateTo()));
            }
            return builder.and(predicates.toArray(new Predicate[0]));
        };
        return bookingRepository.findAll(specification, pageable).map(this::toAdminSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminBookingDetailDto getForAdministration(Long id) throws Exception {
        Booking booking = getBookingById(id);
        return toAdminDetail(booking);
    }

    private AdminBookingSummaryDto toAdminSummary(Booking booking) {
        User owner = booking.getOwnerId() == null
                ? null
                : userRepository.findById(booking.getOwnerId()).orElse(null);
        return new AdminBookingSummaryDto(
                booking.getId(),
                booking.getAccommodation().getId(),
                booking.getOwnerId(),
                owner == null ? null : owner.getName(),
                owner == null ? null : owner.getEmail(),
                booking.getStatusReservation(),
                booking.getInitialDate(),
                booking.getEndDate(),
                booking.getCreationDate(),
                booking.getExpiresDate(),
                booking.getGuests() == null ? 0 : booking.getGuests().size()
        );
    }

    private AdminBookingDetailDto toAdminDetail(Booking booking) {
        AdminBookingSummaryDto summary = toAdminSummary(booking);
        List<AdminBookingGuestDto> guests = booking.getGuests() == null
                ? List.of()
                : booking.getGuests().stream().map(this::toAdminGuest).toList();
        return new AdminBookingDetailDto(
                summary.id(),
                summary.accommodationId(),
                summary.ownerId(),
                summary.ownerName(),
                summary.ownerEmail(),
                summary.status(),
                summary.initialDate(),
                summary.endDate(),
                summary.creationDate(),
                summary.expiresDate(),
                guests
        );
    }

    private AdminBookingGuestDto toAdminGuest(GuestBooking guestBooking) {
        User guest = guestBooking.getGuest();
        return new AdminBookingGuestDto(
                guest.getId(),
                guest.getName(),
                guest.getEmail(),
                guestBooking.isPaid(),
                guestBooking.getPaymentDate()
        );
    }

    @Override
    @Transactional
    public Booking createBooking(BookingDto request, String ownerId) {
        validateBookingRequest(request, ownerId);
        validateRentalTime(request);
        var accommodation = findAccommodation(request);
        List<String> participantIds = new ArrayList<>(request.guestIds());
        if (!participantIds.contains(ownerId)) {
            participantIds.add(ownerId);
        }
        validateAccommodationCapacity(participantIds.size(), accommodation);
        verifyAccommodationStats(accommodation);
        var guests = findGuests(participantIds);

        var guestsBooking = buildGuestsForBooking(guests);
        var booking = buildBooking(accommodation, request, guestsBooking);
        booking.setOwnerId(ownerId);

        Booking savedBooking = bookingRepository.save(booking);
        accommodationRepository.save(accommodation);
        accommodationStatusSender.sendStatusUpdate(
                savedBooking.getAccommodation().getId(),
                StatusAccommodation.UNAVAILABLE
        );

        return savedBooking;
    }

    protected void validateRentalTime(BookingDto request) {
        Integer months = request.rentalMonths();
        if (months == null || months < MIN_MONTHS || months > MAX_MONTHS) {
            throw new BusinessException(RENTAL_TIME_ERROR);
        }

    }

    protected Accommodation findAccommodation(BookingDto request) {
        Accommodation accommodation = accommodationRepository.findByIdForUpdate(request.accommodationId())
                .orElseThrow(() -> new RuntimeException(ACCOMMODATION_NOT_FOUND));

        if (accommodation.getGuestCapacity() <= 0) {
            var details = accommodationClient.getAccommodationById(accommodation.getId());
            if (details != null && details.maxOccupancy() != null && details.maxOccupancy() > 0) {
                accommodation.setGuestCapacity(details.maxOccupancy());
                accommodationRepository.save(accommodation);
            }
        }

        if (accommodation.getGuestCapacity() <= 0) {
            throw new BusinessException("Accommodation capacity is unavailable");
        }

        return accommodation;
    }

    protected void verifyAccommodationStats(Accommodation accommodation) {
        if (accommodation.getStatus() != StatusAccommodation.AVAILABLE) {
            throw new RuntimeException(ACCOMMODATION_NOT_AVAILABLE);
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

    protected List<User> findGuests(List<String> guestIds) {
        return guestIds.stream().map(id -> userRepository.findById(id)
                .filter(user -> user.getStats() == UserStats.AVAILABLE)
                .orElseThrow(() -> new RuntimeException(USER_NOT_FOUND))).toList();
    }

    protected List<GuestBooking> buildGuestsForBooking(List<User> guests) {
        return guests.stream().map(e -> {
            var guestBooking = new GuestBooking();
            guestBooking.setGuest(e);
            guestBooking.setPaid(false);
            return guestBooking;
        }).toList();
    }

    protected void validateAccommodationCapacity(int participantCount, Accommodation accommodation) {
        if (participantCount > accommodation.getGuestCapacity()) {
            throw new RuntimeException(NUMBER_OF_GUESTS_MSG + participantCount +
                    ACCOMMODATION_CAPACITY_MSG + accommodation.getGuestCapacity());
        }
    }

    private void validateBookingRequest(BookingDto request, String ownerId) {
        if (request == null || request.accommodationId() == null || request.accommodationId().isBlank()) {
            throw new BusinessException("O imóvel da reserva é obrigatório");
        }
        if (ownerId == null || ownerId.isBlank()) {
            throw new BusinessException("O responsável pela reserva é obrigatório");
        }
        if (request.guestIds() == null || request.guestIds().isEmpty()) {
            throw new BusinessException("A reserva deve possuir ao menos um participante");
        }
        if (request.guestIds().stream().anyMatch(id -> id == null || id.isBlank())
                || request.guestIds().size() != new HashSet<>(request.guestIds()).size()) {
            throw new BusinessException("Os participantes da reserva devem ser válidos e únicos");
        }
    }

    @Override
    public Booking getBookingById(Long id) throws Exception {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new Exception(BOOKING_NOT_FOUND_MSG + id));
        authorizeBookingAccess(booking);
        return booking;
    }

    private void authorizeBookingAccess(Booking booking) {
        if (SecurityUtil.isAuthenticatedAdmin()) {
            return;
        }
        String userId = SecurityUtil.getAuthenticatedUserId();
        boolean participant = booking.getGuests() != null && booking.getGuests().stream()
                .anyMatch(guest -> guest.getGuest() != null
                        && userId.equals(guest.getGuest().getId()));
        if (!participant && !userId.equals(booking.getOwnerId())) {
            throw new BookingForbiddenException("Você não pode consultar esta reserva");
        }
    }

    @Override
    @Transactional
    public Booking cancelBooking(Long id) throws Exception {
        Booking booking = bookingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new Exception(BOOKING_NOT_FOUND_MSG + id));

        if (!SecurityUtil.isAuthenticatedAdmin()
                && !SecurityUtil.getAuthenticatedUserId().equals(booking.getOwnerId())) {
            throw new BookingForbiddenException("Somente o responsável pela reserva ou um administrador pode cancelá-la");
        }
        if (booking.getStatusReservation() != StatusReservation.WAITING_PAYMENT
                && booking.getStatusReservation() != StatusReservation.CONFIRMED) {
            throw new BookingConflictException("A reserva não pode ser cancelada no estado atual");
        }

        if (booking.getStatusReservation() == StatusReservation.CONFIRMED) {
            refundPaidParticipants(booking);
        }

        booking.setStatusReservation(StatusReservation.CANCELED);
        Booking savedBooking = bookingRepository.save(booking);
        Accommodation accommodation = savedBooking.getAccommodation();
        accommodation.setStatus(StatusAccommodation.AVAILABLE);
        accommodationRepository.save(accommodation);
        accommodationStatusSender.sendStatusUpdate(
                accommodation.getId(),
                StatusAccommodation.AVAILABLE
        );
        return savedBooking;
    }

    private void refundPaidParticipants(Booking booking) {
        if (refundService == null) {
            throw new IllegalStateException("Refund service is not configured");
        }
        if (booking.getGuests() == null) {
            return;
        }
        for (GuestBooking participant : booking.getGuests()) {
            if (!participant.isPaid()) {
                continue;
            }
            if (participant.getRefundTransactionId() != null
                    && !participant.getRefundTransactionId().isBlank()) {
                continue;
            }
            BigDecimal amount = participant.getPaymentAmount() == null
                    ? calculateShareAmount(booking)
                    : BigDecimal.valueOf(participant.getPaymentAmount());
            refundService.refundParticipant(
                    participant.getId(),
                    String.valueOf(booking.getId()),
                    participant.getGuest().getId(),
                    participant.getPaymentTransactionId(),
                    amount);
        }
    }

    @Override
    @Transactional
    public Booking updateBooking(Booking request) throws Exception {
        if (request.getId() == null) {
            throw new IllegalArgumentException("O ID da reserva não pode ser nulo!");
        }

        Booking existingBooking = bookingRepository.findById(request.getId())
                .orElseThrow(() -> new Exception("Reserva não encontrada com o id: " + request.getId()));

        if (!SecurityUtil.isAuthenticatedAdmin()
                && !SecurityUtil.getAuthenticatedUserId().equals(existingBooking.getOwnerId())) {
            throw new BookingForbiddenException("Somente o responsável pela reserva ou um administrador pode atualizá-la");
        }

        if (request.getGuests() != null) {
            throw new BookingConflictException("Participantes só podem ser alterados através do fluxo de convites");
        }
        if (request.getStatusReservation() != null
                && request.getStatusReservation() != existingBooking.getStatusReservation()) {
            throw new BookingConflictException("O estado da reserva só pode ser alterado através das operações do ciclo de vida");
        }

        return bookingRepository.save(existingBooking);
    }

    @Override
    @Transactional
    public BookingDto payBooking(Long bookingId, String userId) throws Exception {
        if (!SecurityUtil.isAuthenticatedAdmin()
                && !SecurityUtil.getAuthenticatedUserId().equals(userId)) {
            throw new BookingForbiddenException("Somente o próprio participante pode realizar este pagamento");
        }

        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new Exception(BOOKING_NOT_FOUND_MSG + bookingId));
        authorizeBookingAccess(booking);

        if (booking.getStatusReservation() != StatusReservation.WAITING_PAYMENT) {
            throw new BookingConflictException("Não é possível pagar a reserva no estado atual");
        }
        if (booking.getExpiresDate() != null && booking.getExpiresDate().isBefore(LocalDateTime.now())) {
            throw new BookingConflictException("O prazo de pagamento da reserva expirou");
        }

        Optional<User> user = userService.findById(userId);
        if (user.isEmpty() || user.get().getStats() != UserStats.AVAILABLE) {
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

        BigDecimal amount = calculateShareAmount(booking);
        PaymentGateway.PaymentResult payment = paymentGateway.charge(
                new PaymentGateway.PaymentRequest(
                        String.valueOf(bookingId), userId, amount,
                        "booking-" + bookingId + "-guest-" + userId));
        if (payment.status() != PaymentStatus.APPROVED) {
            throw new Exception("Pagamento recusado pelo provedor.");
        }

        guestBooking.setPaid(true);
        guestBooking.setPaymentDate(LocalDateTime.now());
        guestBooking.setPaymentTransactionId(payment.transactionId());
        guestBooking.setPaymentProvider(payment.provider());
        guestBooking.setPaymentAmount(amount.doubleValue());

        boolean allGuestsPaid = booking.getGuests().stream().allMatch(participant -> participant.isPaid());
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
                        accommodationClient.getAccommodationById(booking.getAccommodation().getId())
                ))
                .toList();
    }

    @Override
    @Transactional
    public BookingInviteResponseDto createBookingInvite(Long bookingId, BookingInviteRequestDto request) throws Exception {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new InviteNotFoundException("Reserva não encontrada"));

        if (!SecurityUtil.isAuthenticatedAdmin()
                && !SecurityUtil.getAuthenticatedUserId().equals(booking.getOwnerId())) {
            throw new InviteForbiddenException("Somente o responsável pela reserva pode enviar convites");
        }
        if (booking.getStatusReservation() != StatusReservation.WAITING_PAYMENT) {
            throw new InviteConflictException("Convites só podem ser enviados para reservas aguardando pagamento");
        }
        if (booking.getGuests() != null && booking.getGuests().stream()
                .anyMatch(guest -> guest.getGuest().getId().equals(request.guestId()))) {
            throw new InviteConflictException("O usuário já participa desta reserva");
        }

        AccommodationDetailsDto details = accommodationClient.getAccommodationById(booking.getAccommodation().getId());
        if (!isColiving(details)) {
            throw new InviteBadRequestException("Reservas compartilhadas só são permitidas em imóveis do tipo coliving");
        }

        int capacity = resolveCapacity(booking.getAccommodation(), details);
        if (capacity <= 0) {
            throw new InviteBadRequestException("Accommodation capacity is unavailable");
        }
        int currentGuests = booking.getGuests() == null ? 0 : booking.getGuests().size();
        boolean alreadyInBooking = booking.getGuests() != null
                && booking.getGuests().stream().anyMatch(guest -> guest.getGuest().getId().equals(request.guestId()));

        if (capacity > 0 && currentGuests + (alreadyInBooking ? 0 : 1) > capacity) {
            throw new InviteBadRequestException("Número máximo de participantes atingido para este imóvel");
        }

        User guest = userRepository.findById(request.guestId())
                .orElseThrow(() -> new InviteBadRequestException(USER_NOT_FOUND));
        if (guest.getStats() != UserStats.AVAILABLE) {
            throw new InviteBadRequestException("O usuário convidado está desativado");
        }

        BigDecimal shareAmount = calculateShareAmount(booking, currentGuests + 1);

        List<BookingInvite> existingInvites = bookingInviteRepository
                .findByBooking_IdAndGuest_Id(bookingId, request.guestId());
        BookingInvite invite = existingInvites == null || existingInvites.isEmpty()
                ? new BookingInvite()
                : existingInvites.get(existingInvites.size() - 1);
        boolean pendingAndActive = invite.getStatus() == InviteStatus.PENDING
                && (invite.getDeadline() == null || invite.getDeadline().isAfter(LocalDateTime.now()));
        if (pendingAndActive) {
            throw new InviteConflictException("Já existe um convite pendente para este usuário");
        }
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
                guest.getName(),
                guest.getEmail(),
                savedInvite.getStatus(),
                savedInvite.getShareAmount(),
                savedInvite.getDeadline(),
                false,
                false
        );
    }

    @Override
    public List<BookingInviteResponseDto> getBookingInvites(Long bookingId) throws Exception {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new InviteNotFoundException("Reserva não encontrada"));
        authorizeBookingAccess(booking);

        Map<String, BookingInvite> invitesByGuest = new LinkedHashMap<>();
        for (BookingInvite invite : bookingInviteRepository.findByBooking_Id(bookingId)) {
            String guestId = invite.getGuest().getId();
            BookingInvite current = invitesByGuest.get(guestId);
            if (current == null || isNewer(invite, current)) {
                invitesByGuest.put(guestId, invite);
            }
        }

        BigDecimal shareAmount = calculateShareAmount(booking);
        Map<String, BookingInviteResponseDto> participants = new LinkedHashMap<>();

        for (GuestBooking participant : booking.getGuests()) {
            User guest = participant.getGuest();
            BookingInvite invite = invitesByGuest.get(guest.getId());
            boolean owner = guest.getId().equals(booking.getOwnerId())
                    || (booking.getOwnerId() == null && participants.isEmpty());
            participants.put(guest.getId(), new BookingInviteResponseDto(
                    invite == null ? null : String.valueOf(invite.getId()),
                    String.valueOf(bookingId),
                    guest.getId(),
                    guest.getName(),
                    guest.getEmail(),
                    invite == null ? InviteStatus.ACCEPTED : invite.getStatus(),
                    shareAmount,
                    invite == null ? null : invite.getDeadline(),
                    participant.isPaid(),
                    owner
            ));
        }

        for (BookingInvite invite : invitesByGuest.values()) {
            User guest = invite.getGuest();
            participants.putIfAbsent(guest.getId(), new BookingInviteResponseDto(
                    String.valueOf(invite.getId()),
                    String.valueOf(bookingId),
                    guest.getId(),
                    guest.getName(),
                    guest.getEmail(),
                    invite.getStatus(),
                    invite.getShareAmount(),
                    invite.getDeadline(),
                    false,
                    booking.getOwnerId() != null && guest.getId().equals(booking.getOwnerId())
            ));
        }

        return participants.values().stream().toList();
    }

    private boolean isNewer(BookingInvite candidate, BookingInvite current) {
        if (candidate.getCreatedAt() == null) {
            return false;
        }
        return current.getCreatedAt() == null
                || candidate.getCreatedAt().isAfter(current.getCreatedAt());
    }

    private boolean isColiving(AccommodationDetailsDto details) {
        if (details == null) {
            return false;
        }
        if (Boolean.TRUE.equals(details.isSharedHosting())) {
            return true;
        }
        return details.accommodationType() != null
                && details.accommodationType().equalsIgnoreCase("COLIVING");
    }

    private int resolveCapacity(Accommodation accommodation, AccommodationDetailsDto details) {
        if (details != null && details.maxOccupancy() != null && details.maxOccupancy() > 0) {
            return details.maxOccupancy();
        }
        if (accommodation != null && accommodation.getGuestCapacity() > 0) {
            return accommodation.getGuestCapacity();
        }
        return 0;
    }

    private BigDecimal calculateShareAmount(Booking booking) {
        int participantCount = booking == null || booking.getGuests() == null
                ? 0 : booking.getGuests().size();
        return calculateShareAmount(booking, participantCount);
    }

    private BigDecimal calculateShareAmount(Booking booking, int participantCount) {
        if (booking == null || booking.getAccommodation() == null
                || booking.getAccommodation().getPrice() == null
                || participantCount <= 0) {
            return BigDecimal.ZERO;
        }
        long rentalMonths = booking.getInitialDate() == null || booking.getEndDate() == null
                ? 1
                : Math.max(1, java.time.temporal.ChronoUnit.MONTHS.between(
                booking.getInitialDate(), booking.getEndDate()));
        BigDecimal total = BigDecimal.valueOf(booking.getAccommodation().getPrice())
                .multiply(BigDecimal.valueOf(rentalMonths));
        return total.divide(BigDecimal.valueOf(participantCount), 2, RoundingMode.HALF_UP);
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
    private final AccommodationClient accommodationClient;
    private final BookingRepository bookingRepository;

    @Autowired
    InviteServiceImpl(BookingInviteRepository bookingInviteRepository,
                      AccommodationClient accommodationClient,
                      BookingRepository bookingRepository) {
        this.bookingInviteRepository = bookingInviteRepository;
        this.accommodationClient = accommodationClient;
        this.bookingRepository = bookingRepository;
    }

    @Override
    @Transactional
    public InviteRespondResponseDto respondToInvite(Long inviteId, InviteRespondRequestDto request) {
        BookingInvite invite = bookingInviteRepository.findByIdForUpdate(inviteId)
                .orElseThrow(() -> new InviteNotFoundException("Convite não encontrado"));

        String authenticatedUserId = SecurityUtil.getAuthenticatedUserId();
        boolean isAdmin = SecurityUtil.isAuthenticatedAdmin();
        boolean isInvitedGuest = invite.getGuest() != null
                && authenticatedUserId.equals(invite.getGuest().getId());
        if (!isAdmin && !isInvitedGuest) {
            throw new InviteForbiddenException("Somente o convidado pode responder a este convite");
        }

        if (invite.getStatus() != null && invite.getStatus() != InviteStatus.PENDING) {
            throw new InviteConflictException("Este convite já foi respondido");
        }
        if (invite.getDeadline() != null && !invite.getDeadline().isAfter(LocalDateTime.now())) {
            throw new InviteConflictException("O prazo deste convite expirou");
        }

        InviteStatus action = request.action();
        if (action == null || action == InviteStatus.PENDING) {
            throw new InviteBadRequestException("Ação inválida para resposta do convite");
        }

        Booking booking = invite.getBooking();
        if (action == InviteStatus.ACCEPTED) {
            if (invite.getGuest() == null || invite.getGuest().getStats() != UserStats.AVAILABLE) {
                throw new InviteConflictException("O usuário convidado está desativado");
            }
            if (booking == null) {
                throw new InviteConflictException("A reserva deste convite não está disponível");
            }
            booking = bookingRepository.findByIdForUpdate(booking.getId())
                    .orElseThrow(() -> new InviteNotFoundException("Reserva não encontrada"));
            if (booking == null || booking.getStatusReservation() != StatusReservation.WAITING_PAYMENT) {
                throw new InviteConflictException("A reserva não aceita mais novos participantes");
            }
            AccommodationDetailsDto details = accommodationClient.getAccommodationById(
                    booking.getAccommodation().getId());
            int capacity = resolveCapacity(booking.getAccommodation(), details);
            if (capacity <= 0) {
                throw new InviteConflictException("Accommodation capacity is unavailable");
            }
            List<GuestBooking> guests = booking.getGuests() == null
                    ? new ArrayList<>() : booking.getGuests();
            if (capacity > 0 && guests.size() >= capacity) {
                throw new InviteConflictException("Número máximo de participantes atingido para este imóvel");
            }
            GuestBooking participant = new GuestBooking();
            participant.setGuest(invite.getGuest());
            participant.setReservation(booking);
            participant.setPaid(false);
            guests.add(participant);
            booking.setGuests(guests);
            BigDecimal shareAmount = calculateShareAmount(booking, guests.size());
            bookingInviteRepository.findByBooking_Id(booking.getId()).stream()
                    .filter(existingInvite -> existingInvite.getStatus() == InviteStatus.PENDING)
                    .forEach(existingInvite -> existingInvite.setShareAmount(shareAmount));
            bookingRepository.save(booking);
            invite.setBooking(booking);
        }

        invite.setStatus(action);
        BookingInvite savedInvite = bookingInviteRepository.save(invite);

        return new InviteRespondResponseDto(String.valueOf(savedInvite.getId()), savedInvite.getStatus());
    }

    @Override
    @Transactional
    public void cancelInvite(Long inviteId) {
        BookingInvite invite = bookingInviteRepository.findByIdForUpdate(inviteId)
                .orElseThrow(() -> new InviteNotFoundException("Convite não encontrado"));

        Booking booking = invite.getBooking();
        if (booking != null) {
            booking = bookingRepository.findByIdForUpdate(booking.getId())
                    .orElseThrow(() -> new InviteConflictException("A reserva associada não foi encontrada"));
            invite.setBooking(booking);
        }
        String authenticatedUserId = SecurityUtil.getAuthenticatedUserId();
        boolean isAdmin = SecurityUtil.isAuthenticatedAdmin();
        boolean isOwner = booking != null && authenticatedUserId.equals(booking.getOwnerId());
        boolean isInvitedGuest = invite.getGuest() != null
                && authenticatedUserId.equals(invite.getGuest().getId());

        if (!isAdmin && !isOwner && !isInvitedGuest) {
            throw new InviteForbiddenException("Você não pode alterar este convite");
        }
        if (!isAdmin && isOwner && invite.getStatus() != InviteStatus.PENDING) {
            throw new InviteConflictException("Somente convites pendentes podem ser cancelados");
        }

        if (invite.getStatus() == InviteStatus.ACCEPTED) {
            if (booking == null || booking.getStatusReservation() != StatusReservation.WAITING_PAYMENT) {
                throw new InviteConflictException("Participantes não podem ser removidos após a confirmação da reserva");
            }
            if (booking.getGuests() != null && booking.getGuests().stream()
                    .anyMatch(participant -> participant.getGuest() != null
                            && invite.getGuest() != null
                            && invite.getGuest().getId().equals(participant.getGuest().getId())
                            && participant.isPaid())) {
                throw new InviteConflictException("Um participante que já pagou não pode ser removido");
            }
        }

        if (invite.getStatus() == InviteStatus.ACCEPTED
                && booking != null && booking.getGuests() != null && invite.getGuest() != null) {
            booking.getGuests().removeIf(
                    participant -> participant.getGuest() != null
                            && invite.getGuest().getId().equals(participant.getGuest().getId()));
        }
        bookingInviteRepository.delete(invite);
    }

    @Override
    public List<InvitePendingResponseDto> listPendingInvites() {
        String guestId = SecurityUtil.getAuthenticatedUserId();
        List<BookingInvite> invites = bookingInviteRepository
                .findByGuest_IdAndStatusAndBooking_StatusReservationNot(
                        guestId, InviteStatus.PENDING, StatusReservation.CANCELED);
        if (invites == null || invites.isEmpty()) {
            return Collections.emptyList();
        }
        LocalDateTime now = LocalDateTime.now();
        return invites.stream()
                .filter(invite -> invite.getDeadline() == null || invite.getDeadline().isAfter(now))
                .map(this::toPendingResponse)
                .toList();
    }

    private InvitePendingResponseDto toPendingResponse(BookingInvite invite) {
        Booking booking = invite.getBooking();
        AccommodationDetailsDto details = accommodationClient.getAccommodationById(booking.getAccommodation().getId());

        String propertyTitle = details != null && details.title() != null ? details.title() : "";
        String propertyAddress = formatAddress(details);
        String hostName = DEFAULT_HOST_NAME;
        BigDecimal totalAmount = resolveTotalAmount(booking, details);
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

    private int resolveCapacity(Accommodation accommodation, AccommodationDetailsDto details) {
        if (details != null && details.maxOccupancy() != null && details.maxOccupancy() > 0) {
            return details.maxOccupancy();
        }
        return accommodation == null ? 0 : accommodation.getGuestCapacity();
    }

    private String formatAddress(AccommodationDetailsDto details) {
        if (details == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        if (details.address() != null) {
            builder.append(details.address());
        }
        if (details.streetNumber() != null) {
            if (!builder.isEmpty()) {
                builder.append(", ");
            }
            builder.append(details.streetNumber());
        }
        if (details.city() != null) {
            builder.append(" - ").append(details.city());
        }
        if (details.state() != null) {
            builder.append(" - ").append(details.state());
        }
        return builder.toString();
    }

    private BigDecimal resolveTotalAmount(Booking booking, AccommodationDetailsDto details) {
        BigDecimal monthlyPrice = null;
        if (details != null && details.price() != null) {
            monthlyPrice = details.price();
        } else if (booking != null && booking.getAccommodation() != null
                && booking.getAccommodation().getPrice() != null) {
            monthlyPrice = BigDecimal.valueOf(booking.getAccommodation().getPrice());
        }
        if (monthlyPrice == null || booking == null || booking.getInitialDate() == null
                || booking.getEndDate() == null) {
            return BigDecimal.ZERO;
        }
        long rentalMonths = Math.max(1, java.time.temporal.ChronoUnit.MONTHS.between(
                booking.getInitialDate(), booking.getEndDate()));
        return monthlyPrice.multiply(BigDecimal.valueOf(rentalMonths));
    }

    private BigDecimal calculateShareAmount(Booking booking, int participantCount) {
        if (participantCount <= 0) {
            return BigDecimal.ZERO;
        }
        return resolveTotalAmount(booking, null)
                .divide(BigDecimal.valueOf(participantCount), 2, java.math.RoundingMode.HALF_UP);
    }
}
