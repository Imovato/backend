package br.edu.unipampa.imovato.cadastral.entities;

import com.fasterxml.jackson.annotation.JsonProperty;
import br.edu.unipampa.imovato.cadastral.enums.UserType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.core.GrantedAuthority;

import java.io.Serializable;

@Entity
@Table(name = "roles", schema = "cadastral")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Role implements GrantedAuthority, Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @Column(length = 36)
    private String id;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Enumerated(EnumType.STRING)
    @Column(name = "role_name", nullable = false, unique = true, length = 30)
    private UserType roleName;

    @Override
    public String getAuthority() {
        return this.roleName.toString();
    }
}
