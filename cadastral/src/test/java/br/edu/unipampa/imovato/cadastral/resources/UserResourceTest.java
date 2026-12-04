package br.edu.unipampa.imovato.cadastral.resources;

import com.fasterxml.jackson.databind.ObjectMapper;
import br.edu.unipampa.imovato.cadastral.config.security.SecurityUtil;
import br.edu.unipampa.imovato.cadastral.dto.UserDTO;
import br.edu.unipampa.imovato.cadastral.dto.UserResponseDTO;
import br.edu.unipampa.imovato.cadastral.entities.Role;
import br.edu.unipampa.imovato.cadastral.entities.User;
import br.edu.unipampa.imovato.cadastral.enums.UserType;
import br.edu.unipampa.imovato.cadastral.mappers.UserMapper;
import br.edu.unipampa.imovato.cadastral.service.RoleService;
import br.edu.unipampa.imovato.cadastral.service.UserService;
import br.edu.unipampa.imovato.cadastral.validations.ValidationsSignup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserResourceTest {

    @Mock
    private UserService userService;

    @Mock
    private ObjectMapper mapper;
    @Mock
    private ValidationsSignup validation;

    @Mock
    private RoleService roleService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserResource userResource;

    private UserDTO userDto;
    private User user;
    private Role role;

    private MockedStatic<SecurityUtil> securityUtil;


    private String email = "test@unipampa.edu.br";

    @BeforeEach
    void setUp() {

        userDto = new UserDTO(
                "cooper@unipampa.edu.br",
                "Cooper",
                "johnSnow",
                "123.456.789-00",
                "123456",
                "ADMIN",
                UserType.ROLE_ADMINISTRATOR,
                "(11) 99999-9999",
                "123 Main St, Springfield"
        );

        user = User.builder()
                .userName("Cooper")
                .email(email)
                .type(UserType.ROLE_ADMINISTRATOR)
                .roles(new HashSet<>())
                .build();

        role = new Role("1", UserType.ROLE_ADMINISTRATOR);

        userResource.validations = List.of(validation);
        userResource.mapper = mapper;
        userResource.roleService = roleService;
        userResource.passwordEncoder = passwordEncoder;
        ReflectionTestUtils.setField(userResource, "userMapper", userMapper);

        securityUtil = mockStatic(SecurityUtil.class);
        securityUtil.when(SecurityUtil::isAuthenticatedAdmin).thenReturn(true);
        securityUtil.when(() -> SecurityUtil.isOwnerOrAdmin(anyString())).thenReturn(true);

    }

    @org.junit.jupiter.api.AfterEach
    void tearDown() {
        securityUtil.close();
    }

    @Test
    void testSaveUserSuccess() {
        when(roleService.findByName("ROLE_ADMINISTRATOR")).thenReturn(Optional.of(role));
        when(mapper.convertValue(userDto, User.class)).thenReturn(user);
        when(passwordEncoder.encode("123456")).thenReturn("encodedPassword");

        ResponseEntity<Object> response = userResource.saveUser(userDto);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());

        assertTrue(user.getRoles().contains(role));
        assertEquals("encodedPassword", user.getPassword());
        verify(userService).save(user);
    }


    @Test
    void testSaveUserValidationFailure() {
        doThrow(new RuntimeException("Invalid user data")).when(validation).validate(userDto);

        RuntimeException thrown = assertThrows(RuntimeException.class, () -> userResource.saveUser(userDto));
        assertEquals("Invalid user data", thrown.getMessage());
        verify(userService, never()).save(any());
    }

    @Test
    void testGetAllUsersSuccess() {
        Pageable pageable = PageRequest.of(0, 3, Sort.by("id").ascending());
        User user1 = User.builder().build();
        User user2 = User.builder().build();
        List<User> userList = List.of(user1, user2);
        Page<User> userPage = new PageImpl<>(userList, pageable, userList.size());
        when(userService.findAll(pageable)).thenReturn(userPage);

		ResponseEntity<Page<UserResponseDTO>> response = userResource.getAllUsers(pageable);

        assertEquals(HttpStatus.OK, response.getStatusCode());
		assertEquals(2, response.getBody().getTotalElements());
        verify(userService, times(1)).findAll(pageable);
    }

    @Test
    void testGetAllUsersFailure() {
        Pageable pageable = PageRequest.of(0, 3, Sort.by("id").ascending());
        when(userService.findAll(pageable)).thenThrow(new RuntimeException("Database error"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userResource.getAllUsers(pageable);
        });
        assertEquals("Database error", exception.getMessage());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testGetUserByEmailSuccess() {
        when(userService.findByEmail(email)).thenReturn(Optional.of(user));

        ResponseEntity<Object> response = userResource.getUserByEmail(email);

        assertEquals(HttpStatus.OK, response.getStatusCode());
		Optional<UserResponseDTO> responseBody = (Optional<UserResponseDTO>) response.getBody();
        assertNotNull(responseBody);
        assertTrue(responseBody.isPresent());
		assertEquals(email, responseBody.get().email());
    }

    @Test
    void testGetUserByEmailNotFound() {
        when(userService.findByEmail(email)).thenReturn(Optional.empty());

        ResponseEntity<Object> response = userResource.getUserByEmail(email);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Usuário não encontrado para esse email!", response.getBody());
    }

    @Test
    void testGetUserByIdSuccess() {
        when(userService.findById("1")).thenReturn(Optional.of(user));

        ResponseEntity<Object> response = userResource.getUserById("1");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Object responseBody = response.getBody();
        assertNotNull(responseBody);
        assertTrue(responseBody instanceof Optional<?>);

        @SuppressWarnings("unchecked")
		Optional<UserResponseDTO> returnedUser = (Optional<UserResponseDTO>) responseBody;
        assertTrue(returnedUser.isPresent());
		assertEquals("test@unipampa.edu.br", returnedUser.get().email());
    }

    @Test
    void testGetUserByIdNotFound() {
        when(userService.findById("2")).thenReturn(Optional.empty());

        ResponseEntity<Object> response = userResource.getUserById("2");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Usuário não encontrado", response.getBody());
    }

    @Test
    void testUpdateUserSuccess() {
        when(userService.findById("1")).thenReturn(Optional.of(user));
		when(passwordEncoder.encode("123456")).thenReturn("encodedPassword");
        doAnswer(invocation -> {
            UserDTO dto = invocation.getArgument(0);
            User target = invocation.getArgument(1);
            target.setName(dto.name());
            target.setEmail(dto.email());
            return null;
        }).when(userMapper).updateUserFromDto(userDto, user);

        ResponseEntity<Object> response = userResource.updateUser(userDto, "1");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(userService).save(user);
        assertEquals("Cooper", user.getName());
        assertEquals("cooper@unipampa.edu.br", user.getEmail());
		assertEquals("encodedPassword", user.getPassword());
    }

    @Test
    void testUpdateUserNotFound() {
        when(userService.findById("2")).thenReturn(Optional.empty());

        ResponseEntity<Object> response = userResource.updateUser(userDto, "2");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("usuário não encontrado para esse id, portanto não pode ser atualizado!", response.getBody());
        verify(userService, never()).save(any());
    }

    @Test
    void testDeleteUserSuccess() {
        String id = "1";
        when(userService.findById(id)).thenReturn(Optional.of(user));

        ResponseEntity<Object> response = userResource.deleteUser(id);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Usuário deletado!", response.getBody());
        verify(userService).delete(id);
    }

    @Test
    void testDeleteUserNotFound() {
        String id = "2";
        when(userService.findById(id)).thenReturn(Optional.empty());

        ResponseEntity<Object> response = userResource.deleteUser(id);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Usuário não encontrado para esse id, portanto não pode ser deletado!", response.getBody());
        verify(userService, never()).delete(any());
    }

}
