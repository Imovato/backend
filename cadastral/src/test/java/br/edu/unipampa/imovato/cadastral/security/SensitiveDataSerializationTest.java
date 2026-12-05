package br.edu.unipampa.imovato.cadastral.security;

import br.edu.unipampa.imovato.cadastral.config.security.UserDetailsImpl;
import br.edu.unipampa.imovato.cadastral.entities.User;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;

class SensitiveDataSerializationTest {

	private static final String PASSWORD_HASH = "$2a$10$test-password-hash";

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Test
	void userStringRepresentationDoesNotContainPasswordHash() {
		User user = User.builder()
				.email("user@example.com")
				.password(PASSWORD_HASH)
				.build();

		assertFalse(user.toString().contains(PASSWORD_HASH));
	}

	@Test
	void userDetailsStringRepresentationDoesNotContainPasswordHash() {
		UserDetailsImpl userDetails = new UserDetailsImpl(
				"user-id",
				"User",
				"username",
				PASSWORD_HASH,
				"user@example.com",
				List.of(),
				true);

		assertFalse(userDetails.toString().contains(PASSWORD_HASH));
	}

	@Test
	void userJsonDoesNotContainPasswordHash() throws Exception {
		User user = User.builder()
				.email("user@example.com")
				.password(PASSWORD_HASH)
				.build();

		JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(user));

		assertFalse(json.has("password"));
		assertFalse(objectMapper.writeValueAsString(user).contains(PASSWORD_HASH));
	}
}
