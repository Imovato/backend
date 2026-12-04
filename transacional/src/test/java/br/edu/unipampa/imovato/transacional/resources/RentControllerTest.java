//package br.edu.unipampa.imovato.transacional.resources;
//
//import br.edu.unipampa.imovato.transacional.entities.Accommodation;
//import br.edu.unipampa.imovato.transacional.entities.User;
//import br.edu.unipampa.imovato.transacional.response.RentResponse;
//import br.edu.unipampa.imovato.transacional.service.RentService;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//
//import java.time.LocalDate;
//
//@ExtendWith(MockitoExtension.class)
//class RentControllerTest {
//
//
//    @Mock
//    private RentService rentService;
//
//
//
//    private RentResponse rentResponse;
//
//    @BeforeEach
//    void setUp() {
//
//        Accommodation accommodation = new Accommodation();
//        accommodation.setId(6L);
//        accommodation.setPrice(100.0);
//
//        User user = new User();
//        user.setId(2L);
//        user.setName("Cooper");
//
//        rentResponse = new RentResponse(
//                accommodation,
//                LocalDate.of(2023, 1, 17),
//                LocalDate.of(2023, 1, 17)
//        );
//    }
//
//}