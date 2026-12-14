package vn.vnpost.map.mapsvc.seed;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import vn.vnpost.map.mapsvc.place.Place;
import vn.vnpost.map.mapsvc.place.PlaceRepository;
import vn.vnpost.map.mapsvc.place.PlaceStatus;
import vn.vnpost.map.mapsvc.place.Visibility;
import vn.vnpost.map.mapsvc.province.ProvinceRepository;
import vn.vnpost.map.mapsvc.search.PlaceSearchService;

/**
 * Loads the 34 provinces and 1000 simulated places on first start (profiles local and dev).
 * Running it again does nothing once places exist. Business names, phone numbers and ward
 * names are synthetic; coordinates are spread around each province's administrative centre.
 */
@Component
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true")
public class SeedDataRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDataRunner.class);

    private static final String[][] CATEGORIES = {
            {"post_office", "Bưu cục"},
            {"restaurant", "Nhà hàng"},
            {"cafe", "Cà phê"},
            {"pharmacy", "Nhà thuốc"},
            {"hospital", "Bệnh viện"},
            {"school", "Trường học"},
            {"supermarket", "Siêu thị"},
            {"bank", "Ngân hàng"},
            {"hotel", "Khách sạn"},
            {"gas_station", "Cây xăng"},
    };
    private static final String[] NAME_WORDS = {
            "An Phú", "Bình Minh", "Hòa Bình", "Thành Công", "Phú Quý", "Sao Mai", "Hồng Hà", "Trường Sơn",
            "Hướng Dương", "Ánh Dương", "Tân Tiến", "Đông Á", "Kim Long", "Phương Nam", "Hoa Sen", "Việt Hưng"};
    private static final String[] STREETS = {
            "Lê Lợi", "Trần Hưng Đạo", "Nguyễn Huệ", "Hai Bà Trưng", "Lý Thường Kiệt", "Quang Trung",
            "Hùng Vương", "Nguyễn Trãi", "Lê Duẩn", "Điện Biên Phủ", "Phan Chu Trinh", "Nguyễn Du"};

    private final SeedProperties props;
    private final ProvinceRepository provinces;
    private final PlaceRepository places;
    private final PlaceSearchService search;

    public SeedDataRunner(SeedProperties props, ProvinceRepository provinces, PlaceRepository places,
                          PlaceSearchService search) {
        this.props = props;
        this.provinces = provinces;
        this.places = places;
        this.search = search;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (provinces.count() == 0) {
            provinces.saveAll(VietnamProvinces.ALL.stream().map(VietnamProvinces.Entry::province).toList());
        }
        if (places.count() > 0) {
            log.info("Seed skipped: places already exist");
            return;
        }
        List<Place> created = places.saveAll(generate(props.places(), new Random(props.randomSeed())));
        log.info("Seeded {} places across {} provinces", created.size(), VietnamProvinces.ALL.size());
        try {
            search.index(created);
        } catch (RuntimeException ex) {
            log.warn("Could not index seed places in Meilisearch; the index sync job will retry: {}", ex.toString());
        }
    }

    static List<Place> generate(int count, Random random) {
        List<VietnamProvinces.Entry> all = VietnamProvinces.ALL;
        int totalWeight = all.stream().mapToInt(VietnamProvinces.Entry::weight).sum();
        List<Place> result = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            VietnamProvinces.Entry entry = pickWeighted(all, totalWeight, random);
            String[] category = CATEGORIES[random.nextInt(CATEGORIES.length)];
            String name = category[1] + " " + NAME_WORDS[random.nextInt(NAME_WORDS.length)];
            // Spread within roughly 6 km of the centre; cities get a tighter spread.
            double spread = entry.province().isCity() ? 0.04 : 0.06;
            double lat = entry.province().getCenterLat() + (random.nextDouble() * 2 - 1) * spread;
            double lng = entry.province().getCenterLng() + (random.nextDouble() * 2 - 1) * spread;

            Place place = new Place(String.format("VNP-%06d", i), name, category[0],
                    round6(lat), round6(lng), entry.province().getCode());
            place.setAddress(String.valueOf(1 + random.nextInt(300)), "Đường " + STREETS[random.nextInt(STREETS.length)],
                    (entry.province().isCity() ? "Phường " : "Xã ") + "Mô phỏng " + (1 + random.nextInt(12)));
            place.setPhone(String.format("09%08d", random.nextInt(100_000_000)));
            if (random.nextInt(4) == 0) {
                place.setWebsite("https://example.vn/" + place.getPublicId().toLowerCase());
            }
            int s = random.nextInt(100);
            place.setStatus(s < 90 ? PlaceStatus.OPEN : s < 97 ? PlaceStatus.TEMPORARILY_CLOSED : PlaceStatus.PERMANENTLY_CLOSED);
            place.setVisibility(Visibility.PUBLISHED);
            result.add(place);
        }
        return result;
    }

    private static VietnamProvinces.Entry pickWeighted(List<VietnamProvinces.Entry> all, int totalWeight, Random random) {
        int r = random.nextInt(totalWeight);
        for (VietnamProvinces.Entry entry : all) {
            r -= entry.weight();
            if (r < 0) {
                return entry;
            }
        }
        return all.get(all.size() - 1);
    }

    private static double round6(double v) {
        return Math.round(v * 1_000_000d) / 1_000_000d;
    }
}
