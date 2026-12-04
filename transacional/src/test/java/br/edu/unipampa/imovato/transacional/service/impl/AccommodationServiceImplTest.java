//package br.edu.unipampa.imovato.transacional.service.impl;
//
//import br.edu.unipampa.imovato.transacional.entities.Accommodation;
//import br.edu.unipampa.imovato.transacional.enums.StatusAccommodation;
//import br.edu.unipampa.imovato.transacional.repository.AccommodationRepository;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.InjectMocks;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//
//import java.util.Optional;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//@ExtendWith(MockitoExtension.class)
//class AccommodationServiceImplTest {
//
//    @Mock
//    private AccommodationRepository accommodationRepository;
//
//    @InjectMocks
//    private AccommodationServiceImpl accommodationService;
//
//    private Accommodation mockAccommodation;
//
//    @BeforeEach
//    void setUp() {
//        mockAccommodation = new Accommodation();
//        mockAccommodation.setId("abc");
//        mockAccommodation.setPrice(500.00);
//    }
//
//
//    @Test
//    void testFindAccommodationByIdSuccess() {
//        when(accommodationRepository.findById("abc")).thenReturn(Optional.of(mockAccommodation));
//
//        Optional<Accommodation> result = accommodationService.findAccommodationById("abc");
//
//        assertTrue(result.isPresent());
//        assertEquals(1L, result.get().getId());
//        assertEquals(500.00, result.get().getPrice());
//        verify(accommodationRepository, times(1)).findById("abc");
//    }
//
//    @Test
//    void testFindAccommodationByIdNotFound() {
//        when(accommodationRepository.findById("xyz")).thenReturn(Optional.empty());
//
//        Optional<Accommodation> result = accommodationService.findAccommodationById("xyz");
//
//        assertFalse(result.isPresent());
//        verify(accommodationRepository, times(1)).findById("xyz");
//    }
//
//    @Test
//    void testChangeStatusForRentedSuccess() {
//        mockAccommodation.setStatus(StatusAccommodation.RENTED);
//
//        accommodationService.changeStatusForRented(mockAccommodation);
//
//        verify(accommodationRepository, times(1)).save(mockAccommodation);
//    }
//
//}