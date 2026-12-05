package br.edu.unipampa.imovato.transacional.entities;

import br.edu.unipampa.imovato.transacional.enums.UserStats;
import br.edu.unipampa.imovato.transacional.enums.UserType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "users")
public class User implements Serializable {

    @Serial
    private static final long serialVersionUID = -9206949953784522451L;

    @Id
    private String id;

    private String name;

    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_type", length = 30, nullable = false)
    private UserType userType;

    @Enumerated(EnumType.STRING)
    private UserStats stats;

    private long sourceVersion;

}
