package com.example.rent.entities;

import com.example.rent.enums.AccommodationType;
import com.example.rent.enums.StatusAccommodation;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Accommodation implements Serializable {

    @Serial
    private static final long serialVersionUID = 6742147475962430968L;

    @Id
    @EqualsAndHashCode.Include
    private String id;

    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(precision = 12, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    private StatusAccommodation status;

    @Column(name = "max_occupancy")
    private int guestCapacity;

    private int roomCount;

    private int bathroomCount;

    private int streetNumber;

    private int imageCount;

    private boolean allowsPets;

    private boolean allowsChildren;

    @Column(name = "is_shared_hosting")
    private boolean sharedHosting;

    @Column(name = "is_authorized_announcement")
    private boolean authorizedAnnouncement;

    @Enumerated(EnumType.STRING)
    private AccommodationType type;

    private String city;

    private String state;

    private String neighborhood;

    private String address;

    private String zipCode;

    @Column(name = "host_id")
    private String hostId;

    @JsonIgnore
    @ToString.Exclude
    @Builder.Default
    @ElementCollection
    @OrderColumn(name = "position")
    @CollectionTable(name = "accommodation_images", joinColumns = @JoinColumn(name = "accommodation_id"))
    @Column(name = "url", columnDefinition = "text")
    private List<String> imagesUrls = new ArrayList<>();

}
