package br.edu.unipampa.imovato.cadastral.mappers;

import br.edu.unipampa.imovato.cadastral.dto.UserDTO;
import br.edu.unipampa.imovato.cadastral.entities.User;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserMapper {


    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateUserFromDto(UserDTO dto, @MappingTarget User entity);

}
