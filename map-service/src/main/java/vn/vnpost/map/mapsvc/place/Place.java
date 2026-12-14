package vn.vnpost.map.mapsvc.place;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import vn.vnpost.map.mapsvc.search.TextNormalizer;

@Entity
@Table(name = "place", indexes = {
        @Index(name = "ix_place_public_id", columnList = "public_id", unique = true),
        @Index(name = "ix_place_lat_lng", columnList = "lat,lng"),
        @Index(name = "ix_place_province", columnList = "province_code"),
        @Index(name = "ix_place_name_norm", columnList = "name_normalized")
})
public class Place {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Public id shown to users, e.g. VNP-000001. */
    @Column(name = "public_id", nullable = false, length = 16)
    private String publicId;

    @Column(nullable = false, length = 200)
    private String name;

    /** Name without Vietnamese diacritics, lower case: used by the MySQL LIKE search fallback. */
    @Column(name = "name_normalized", nullable = false, length = 200)
    private String nameNormalized;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(length = 20)
    private String phone;

    @Column(length = 255)
    private String website;

    @Column(nullable = false)
    private double lat;

    @Column(nullable = false)
    private double lng;

    @Column(name = "house_number", length = 30)
    private String houseNumber;

    @Column(length = 150)
    private String street;

    @Column(name = "ward_name", length = 100)
    private String wardName;

    @Column(name = "province_code", nullable = false, length = 8)
    private String provinceCode;

    @Column(nullable = false, length = 50)
    private String country = "Việt Nam";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PlaceStatus status = PlaceStatus.OPEN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Visibility visibility = Visibility.PENDING;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Place() {
    }

    public Place(String publicId, String name, String category, double lat, double lng, String provinceCode) {
        this.publicId = publicId;
        this.name = name;
        this.category = category;
        this.lat = lat;
        this.lng = lng;
        this.provinceCode = provinceCode;
    }

    @PrePersist
    @PreUpdate
    void beforeSave() {
        nameNormalized = TextNormalizer.normalize(name);
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getPublicId() {
        return publicId;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public double getLat() {
        return lat;
    }

    public double getLng() {
        return lng;
    }

    public String getHouseNumber() {
        return houseNumber;
    }

    public String getStreet() {
        return street;
    }

    public String getWardName() {
        return wardName;
    }

    public void setAddress(String houseNumber, String street, String wardName) {
        this.houseNumber = houseNumber;
        this.street = street;
        this.wardName = wardName;
    }

    public String getProvinceCode() {
        return provinceCode;
    }

    public String getCountry() {
        return country;
    }

    public PlaceStatus getStatus() {
        return status;
    }

    public void setStatus(PlaceStatus status) {
        this.status = status;
    }

    public Visibility getVisibility() {
        return visibility;
    }

    public void setVisibility(Visibility visibility) {
        this.visibility = visibility;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
