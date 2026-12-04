package br.edu.unipampa.imovato.cadastral.resources;

import com.fasterxml.jackson.databind.ObjectMapper;
import br.edu.unipampa.imovato.cadastral.config.security.SecurityUtil;
import br.edu.unipampa.imovato.cadastral.dto.UserDTO;
import br.edu.unipampa.imovato.cadastral.dto.AdminPasswordResetDTO;
import br.edu.unipampa.imovato.cadastral.dto.AdminUserResponseDTO;
import br.edu.unipampa.imovato.cadastral.dto.AdminUserUpdateDTO;
import br.edu.unipampa.imovato.cadastral.dto.UserResponseDTO;
import br.edu.unipampa.imovato.cadastral.entities.Role;
import br.edu.unipampa.imovato.cadastral.entities.User;
import br.edu.unipampa.imovato.cadastral.enums.UserStats;
import br.edu.unipampa.imovato.cadastral.mappers.UserMapper;
import br.edu.unipampa.imovato.cadastral.service.RoleService;
import br.edu.unipampa.imovato.cadastral.service.UserService;
import br.edu.unipampa.imovato.cadastral.validations.ValidationsSignup;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Log4j2
@RestController
@RequestMapping("/users")
public class UserResource {

	private static final String ROLE_NOT_FOUND = "Perfil de acesso não encontrado.";
	private static final String USER_NOT_FOUND_BY_EMAIL = "Usuário não encontrado para esse email!";
	private static final String USER_NOT_FOUND_BY_ID = "Usuário não encontrado";
	private static final String USER_NOT_FOUND_FOR_UPDATE = "usuário não encontrado para esse id, portanto não pode ser atualizado!";
	private static final String USER_NOT_FOUND_FOR_DELETE = "Usuário não encontrado para esse id, portanto não pode ser deletado!";
	private static final String USER_SAVED_SUCCESSFULLY_LOG = "Usuário salvo com sucesso";
	private static final String ACTION_NOT_AUTHORIZED = "Você não pode executar essa ação";
	private static final String USER_NOT_FOUND = "Usuário não encontrado";

	private UserService userService;

	ObjectMapper mapper;
	List<ValidationsSignup> validations;
	RoleService roleService;
	PasswordEncoder passwordEncoder;
	private final UserMapper userMapper;

	public UserResource(UserService userService, ObjectMapper mapper, List<ValidationsSignup> validations,
			RoleService roleService, PasswordEncoder passwordEncoder, UserMapper userMapper) {
		this.userService = userService;
		this.mapper = mapper;
		this.validations = validations;
		this.roleService = roleService;
		this.passwordEncoder = passwordEncoder;
		this.userMapper = userMapper;
	}

	@PostMapping
	@Operation(summary = "Salva um usuario")
	public ResponseEntity<Object> saveUser(@RequestBody UserDTO userDto) {
		this.validations.forEach(e -> e.validate(userDto));

		Role role = roleService.findByName(userDto.type().name()).orElseThrow( () -> new RuntimeException(ROLE_NOT_FOUND));

		var user = mapper.convertValue(userDto, User.class);
		user.setPassword(passwordEncoder.encode(userDto.password()));
		user.setType(userDto.type());
		user.setCreationDate(LocalDateTime.now(ZoneId.of("UTC")));
		user.setLastUpdateDate(LocalDateTime.now(ZoneId.of("UTC")));
		user.getRoles().add(role);
		user.setStats(UserStats.AVAILABLE);
		userService.save(user);
		log.info(USER_SAVED_SUCCESSFULLY_LOG);
		return new ResponseEntity<>(HttpStatus.CREATED);
	}


	@PreAuthorize( "hasRole('ADMINISTRATOR')" )
	@GetMapping
	@Operation(summary = "Retorna todos os usuários cadastrados")
	public ResponseEntity<Page<UserResponseDTO>> getAllUsers(
			@PageableDefault(page = 0, size = 3, direction = Sort.Direction.ASC) Pageable pageable) {
		Page<User> users = userService.findAll(pageable);
		if (!SecurityUtil.isAuthenticatedAdmin()) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Page.empty());
		}
		return ResponseEntity.status(HttpStatus.OK).body(users.map(this::toResponse));
	}

	@PreAuthorize( "hasAnyRole('ADMINISTRATOR', 'HOST', 'GUEST')" )
	@GetMapping("email/{email}")
	@Operation(summary = "Retorna um usuario pelo email")
	public ResponseEntity<Object> getUserByEmail(@PathVariable("email") String email) {
		Optional<User> user = userService.findByEmail(email);
		if (user.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(USER_NOT_FOUND_BY_EMAIL);
		}
//		userService.isOwnerOrAdmin(user);
		return new ResponseEntity<>(user.map(this::toResponse), HttpStatus.OK);
	}

	@PreAuthorize( "hasAnyRole('ADMINISTRATOR', 'HOST', 'GUEST')" )
	@GetMapping("{id}")
	@Operation(summary = "Retorna um usuario pelo id")
	public ResponseEntity<Object> getUserById(@PathVariable("id") String id) {
		Optional<User> user = userService.findById(id);
		if (user.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(USER_NOT_FOUND_BY_ID);
		}
		userService.isOwnerOrAdmin(user);
		return new ResponseEntity<>(user.map(this::toResponse), HttpStatus.OK);
	}

	@PreAuthorize( "hasAnyRole('ADMINISTRATOR', 'HOST', 'GUEST')" )
	@PutMapping("{id}")
	@Operation(summary = "Atualiza um usuario pelo id")
	public ResponseEntity<Object> updateUser(@RequestBody  UserDTO userDTO, @PathVariable("id")String id) {
		Optional<User> user = userService.findById(id);
		if (user.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(USER_NOT_FOUND_FOR_UPDATE);
		}
		if (userDTO.type() != user.get().getType()) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ACTION_NOT_AUTHORIZED);
		}
		userService.isOwnerOrAdmin(user);
		var userModel = user.get();
		userMapper.updateUserFromDto(userDTO, userModel);
		userModel.setPassword(passwordEncoder.encode(userDTO.password()));
		userService.save(userModel);
		return new ResponseEntity<>(toResponse(userModel), HttpStatus.OK);
	}

	@PreAuthorize( "hasAnyRole('ADMINISTRATOR', 'HOST', 'GUEST')" )
	@DeleteMapping("{id}")
	@Operation(summary = "Remove um usuario pelo seu id")
	public ResponseEntity<Object> deleteUser(@PathVariable("id") String id) {
		Optional<User> user = userService.findById(id);
		if (user.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(USER_NOT_FOUND_FOR_DELETE);
		}
		userService.isOwnerOrAdmin(user);
		userService.delete(id);
		return ResponseEntity.status(HttpStatus.OK).body("Usuário deletado!");
	}

	@PreAuthorize("hasRole('ADMINISTRATOR')")
	@GetMapping("admin")
	@Operation(summary = "Lista usuários para administração sem expor senhas")
	public ResponseEntity<Page<AdminUserResponseDTO>> getAdminUsers(
			@RequestParam(required = false, defaultValue = "") String email,
			@PageableDefault(page = 0, size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
		Page<User> userPage = email.isBlank()
				? userService.findAll(pageable)
				: userService.findAllByEmail(email.trim(), pageable);
		Page<AdminUserResponseDTO> users = userPage.map(this::toAdminResponse);
		return ResponseEntity.ok(users);
	}

	@PreAuthorize("hasRole('ADMINISTRATOR')")
	@GetMapping("admin/{id}")
	@Operation(summary = "Consulta um usuário para administração sem expor senha")
	public ResponseEntity<Object> getAdminUser(@PathVariable String id) {
		Optional<User> user = userService.findById(id);
		if (user.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(USER_NOT_FOUND);
		}
		return ResponseEntity.ok(toAdminResponse(user.get()));
	}

	@PreAuthorize("hasRole('ADMINISTRATOR')")
	@PutMapping("admin/{id}")
	@Operation(summary = "Atualiza os dados de um usuário sem alterar sua senha")
	public ResponseEntity<Object> updateAdminUser(
			@PathVariable String id,
			@Valid @RequestBody AdminUserUpdateDTO request) {
		Optional<User> userOptional = userService.findById(id);
		if (userOptional.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(USER_NOT_FOUND);
		}

		User user = userOptional.get();
		if (SecurityUtil.getAuthenticatedUserId().equals(id)
				&& request.type() != br.edu.unipampa.imovato.cadastral.enums.UserType.ROLE_ADMINISTRATOR) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body("O administrador atual não pode remover a própria permissão.");
		}

		if (!user.getEmail().equals(request.email()) && userService.existsByEmail(request.email())) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body("Email já cadastrado.");
		}
		if (!user.getUserName().equals(request.userName()) && userService.existsByUserName(request.userName())) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body("Nome de usuário já cadastrado.");
		}
		if (!user.getCpf().equals(request.cpf()) && userService.existsByCpf(request.cpf())) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body("CPF já cadastrado.");
		}

		Role role = roleService.findByName(request.type().name())
				.orElseThrow(() -> new IllegalStateException(ROLE_NOT_FOUND));
		user.setEmail(request.email());
		user.setName(request.name());
		user.setUserName(request.userName());
		user.setCpf(request.cpf());
		user.setType(request.type());
		user.setRoles(new java.util.HashSet<>(List.of(role)));
		user.setLastUpdateDate(LocalDateTime.now(ZoneId.of("UTC")));
		userService.save(user);
		return ResponseEntity.ok(toAdminResponse(user));
	}

	@PreAuthorize("hasRole('ADMINISTRATOR')")
	@PostMapping("admin/{id}/password-reset")
	@Operation(summary = "Redefine a senha de um usuário")
	public ResponseEntity<Object> resetAdminUserPassword(
			@PathVariable String id,
			@Valid @RequestBody AdminPasswordResetDTO request) {
		Optional<User> userOptional = userService.findById(id);
		if (userOptional.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(USER_NOT_FOUND);
		}

		User user = userOptional.get();
		user.setPassword(passwordEncoder.encode(request.password()));
		user.setLastUpdateDate(LocalDateTime.now(ZoneId.of("UTC")));
		userService.save(user);
		return ResponseEntity.noContent().build();
	}

	@PreAuthorize("hasRole('ADMINISTRATOR')")
	@DeleteMapping("admin/{id}")
	@Operation(summary = "Desativa um usuário")
	public ResponseEntity<Object> deactivateAdminUser(@PathVariable String id) {
		if (SecurityUtil.getAuthenticatedUserId().equals(id)) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body("O administrador atual não pode desativar a própria conta.");
		}
		Optional<User> user = userService.findById(id);
		if (user.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(USER_NOT_FOUND);
		}
		userService.delete(id);
		return ResponseEntity.noContent().build();
	}

	private AdminUserResponseDTO toAdminResponse(User user) {
		return new AdminUserResponseDTO(
				user.getId(), user.getEmail(), user.getName(), user.getUserName(), user.getCpf(),
				user.getType(), user.getStats(), user.getCreationDate(), user.getLastUpdateDate());
	}

	private UserResponseDTO toResponse(User user) {
		return new UserResponseDTO(
				user.getId(), user.getEmail(), user.getName(), user.getUserName(), user.getCpf(),
				user.getType(), user.getStats(), user.getCreationDate(), user.getLastUpdateDate());
	}
}
