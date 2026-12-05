package br.edu.unipampa.imovato.cadastral.service.impl;

import br.edu.unipampa.imovato.cadastral.config.security.SecurityUtil;
import br.edu.unipampa.imovato.cadastral.entities.User;
import br.edu.unipampa.imovato.cadastral.enums.UserStats;
import br.edu.unipampa.imovato.cadastral.repository.UserRepository;
import br.edu.unipampa.imovato.cadastral.sender.UserSender;
import br.edu.unipampa.imovato.cadastral.service.UserService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {

	private static final String USER_NOT_AUTHORIZED = "Você não tem permissão para acessar esse recurso.";
	private UserRepository userRepository;
	private UserSender userSender;

	public UserServiceImpl(UserRepository repository, UserSender userSend) {
		this.userRepository = repository;
		this.userSender = userSend;
	}

	@Override
	@Transactional
	public void save(User user) {
		user.setEventVersion(user.getEventVersion() + 1);
		User userSaved = userRepository.save(user);
		userSender.sendMessage(userSaved);
	}

	@Override
	public List<User> findAll() {
		return userRepository.findAll();
	}

	@Override
	public void delete(String id) {
		User user = userRepository.findById(id)
				.orElseThrow(() -> new EntityNotFoundException("User not found with id: " + id));
		user.setStats(UserStats.UNAVAILABLE);
		user.setEventVersion(user.getEventVersion() + 1);
		userRepository.save(user);
		userSender.sendMessage(user);
	}

	@Override
	public Optional<User> findByEmail(String email) {
		return userRepository.findUserByEmail(email);
	}

	@Override
	public Optional<User> findById(String id) {
		return userRepository.findById(id);
	}

	@Override
	public boolean existsByUserName(String username) {
		return userRepository.existsByUserName(username);
	}

	@Override
	public boolean existsByEmail(String email) {
		return userRepository.existsByEmail(email);
	}

	@Override
	public boolean existsByCpf(String cpf) {
		return userRepository.existsByCpf(cpf);
	}

	@Override
	public Page<User> findAll(Pageable pageable) {
		return userRepository.findAll(pageable);
	}

	@Override
	public Page<User> findAllByEmail(String email, Pageable pageable) {
		return userRepository.findByEmailContainingIgnoreCase(email, pageable);
	}

	@Override
	public void isOwnerOrAdmin(Optional<User> user) {
		if (!SecurityUtil.isOwnerOrAdmin(user.get().getId())) {
			throw new AccessDeniedException(USER_NOT_AUTHORIZED);
		}
	}




}
