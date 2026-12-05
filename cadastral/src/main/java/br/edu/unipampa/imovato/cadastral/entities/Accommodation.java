package br.edu.unipampa.imovato.cadastral.entities;

import br.edu.unipampa.imovato.cadastral.enums.AccommodationStats;
import br.edu.unipampa.imovato.cadastral.enums.AccommodationType;
import lombok.Builder;
import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Builder
@Entity
@Table(name = "accommodations", schema = "cadastral")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Accommodation {

    @Id
    @Column(length = 36)
    private String id;
    @Column(nullable = false)
    private String title;
    private String description;
    private BigDecimal price;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "accommodation_images", schema = "cadastral", joinColumns = @JoinColumn(name = "accommodation_id"))
    @Column(name = "image_url")
    private List<String> imagesUrls;
    private int roomCount;
    private int bathroomCount;
    private boolean allowsPets;
    private boolean allowsChildren;
    private boolean isSharedHosting;
    private boolean isAuthorizedAnnouncement;
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private AccommodationType type;
    private String city;
    private String neighborhood;
    private int streetNumber;
    private String zipCode;
    private String address;
    private String state;
    private int imageCount;
    private int maxOccupancy;
    private String hostId;
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private AccommodationStats stats;

    private Long statusVersion;

    private boolean administrativelyUnavailable;

    @Version
    private Long version;

    @jakarta.persistence.PrePersist
    private void assignId() {
        if (id == null || id.isBlank()) {
            id = UUID.randomUUID().toString();
        }
    }

}
