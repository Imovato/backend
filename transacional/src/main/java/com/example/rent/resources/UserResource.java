package com.example.rent.resources;

import com.example.rent.dto.UserRequestDto;
import com.example.rent.dto.UserResponseDto;
import com.example.rent.entities.User;
import com.example.rent.mapper.UserMapper;
import com.example.rent.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Log4j2
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserResource {

    private static final String USUARIO_NAO_ENCONTRADO_POR_EMAIL = "Usuário não encontrado para esse email!";
    private static final String ACAO_NAO_AUTORIZADA = "Você não pode executar essa ação";
    private static final String USUARIO_DELETADO = "Usuário deletado!";

    private final UserService userService;
    private final UserMapper userMapper;

    @PostMapping
    @Operation(summary = "Salva um usuario")
    public ResponseEntity<Void> saveUser(@RequestBody UserRequestDto userDto) {
        User usuario = userService.register(userDto);
        log.info("Usuário salvo com sucesso, username: {}", usuario.getUserName());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @GetMapping
    @Operation(summary = "Retorna todos os usuários cadastrados")
    public ResponseEntity<Page<UserResponseDto>> getAllUsers(
            @PageableDefault(size = 3, direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(userService.findAll(pageable).map(userMapper::toResponse));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'HOST', 'GUEST')")
    @GetMapping("email/{email}")
    @Operation(summary = "Retorna um usuario pelo email")
    public ResponseEntity<Object> getUserByEmail(@PathVariable("email") String email) {
        return userService.findByEmail(email)
                .<ResponseEntity<Object>>map(usuario -> ResponseEntity.ok(userMapper.toResponse(usuario)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(USUARIO_NAO_ENCONTRADO_POR_EMAIL));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'HOST', 'GUEST')")
    @GetMapping("{id}")
    @Operation(summary = "Retorna um usuario pelo id")
    public ResponseEntity<UserResponseDto> getUserById(@PathVariable("id") String id) {
        User usuario = userService.findByIdOrThrow(id);
        userService.isOwnerOrAdmin(usuario);
        return ResponseEntity.ok(userMapper.toResponse(usuario));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'HOST', 'GUEST')")
    @PutMapping("{id}")
    @Operation(summary = "Atualiza um usuario pelo id")
    public ResponseEntity<Object> updateUser(@RequestBody UserRequestDto userDto, @PathVariable("id") String id) {
        User usuario = userService.findByIdOrThrow(id);
        if (userDto.type() != usuario.getUserType()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ACAO_NAO_AUTORIZADA);
        }
        userService.isOwnerOrAdmin(usuario);
        return ResponseEntity.ok(userMapper.toResponse(userService.update(usuario, userDto)));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'HOST', 'GUEST')")
    @DeleteMapping("{id}")
    @Operation(summary = "Remove um usuario pelo seu id")
    public ResponseEntity<Object> deleteUser(@PathVariable("id") String id) {
        User usuario = userService.findByIdOrThrow(id);
        userService.isOwnerOrAdmin(usuario);
        userService.softDelete(usuario);
        return ResponseEntity.ok(USUARIO_DELETADO);
    }
}
