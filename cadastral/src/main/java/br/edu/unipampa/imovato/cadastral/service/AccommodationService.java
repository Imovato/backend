package br.edu.unipampa.imovato.cadastral.service;

import br.edu.unipampa.imovato.cadastral.dto.AccommodationFilterDTO;
import br.edu.unipampa.imovato.cadastral.entities.Accommodation;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public interface AccommodationService {

	void save(Accommodation hosting, MultipartFile[] images) throws IOException;

	Optional<Accommodation> findById(String id);

	List<Accommodation> findAll();

	List<Accommodation> findByFilters(AccommodationFilterDTO filters);

	List<Accommodation> findByAdminFilters(AccommodationFilterDTO filters);

	void delete(String id);

	boolean existsByCodAddressAndNumber(String codeAddress, int number);

	boolean existsByCodAddressAndNumberAndIdNot(String codeAddress, int number, String id);

	void validateAuthorizationUser(Optional<Accommodation> accommodation);

}
