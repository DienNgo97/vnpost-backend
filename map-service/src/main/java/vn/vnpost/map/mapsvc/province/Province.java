package vn.vnpost.map.mapsvc.province;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One of the 34 provinces and centrally-run cities (two-level administration from 1 July 2025). */
@Entity
@Table(name = "province")
public class Province {

    @Id
    @Column(length = 8)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    /** True for the 6 centrally-run cities. */
    @Column(nullable = false)
    private boolean city;

    @Column(name = "center_lat", nullable = false)
    private double centerLat;

    @Column(name = "center_lng", nullable = false)
    private double centerLng;

    protected Province() {
    }

    public Province(String code, String name, boolean city, double centerLat, double centerLng) {
        this.code = code;
        this.name = name;
        this.city = city;
        this.centerLat = centerLat;
        this.centerLng = centerLng;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public boolean isCity() {
        return city;
    }

    public double getCenterLat() {
        return centerLat;
    }

    public double getCenterLng() {
        return centerLng;
    }
}
