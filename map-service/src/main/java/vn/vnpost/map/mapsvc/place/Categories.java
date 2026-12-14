package vn.vnpost.map.mapsvc.place;

import java.util.LinkedHashMap;
import java.util.Map;

/** Place categories: code to Vietnamese label. */
public final class Categories {

    public static final Map<String, String> ALL;

    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("post_office", "Bưu cục");
        m.put("restaurant", "Nhà hàng");
        m.put("cafe", "Cà phê");
        m.put("pharmacy", "Nhà thuốc");
        m.put("hospital", "Bệnh viện");
        m.put("school", "Trường học");
        m.put("supermarket", "Siêu thị");
        m.put("bank", "Ngân hàng");
        m.put("hotel", "Khách sạn");
        m.put("gas_station", "Cây xăng");
        m.put("other", "Khác");
        ALL = java.util.Collections.unmodifiableMap(m);
    }

    private Categories() {
    }

    public static void requireValid(String code) {
        if (code == null || !ALL.containsKey(code)) {
            throw new IllegalArgumentException("Unknown category: " + code);
        }
    }
}
