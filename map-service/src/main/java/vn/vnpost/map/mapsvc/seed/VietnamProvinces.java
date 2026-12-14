package vn.vnpost.map.mapsvc.seed;

import java.util.List;

import vn.vnpost.map.mapsvc.province.Province;

/**
 * The 34 provincial-level units in effect from 1 July 2025, with the approximate coordinates
 * of each administrative centre and a weight used to spread seed places (bigger cities get more).
 * Codes here are internal placeholders; replace with the official codes when importing the
 * official ward list.
 */
final class VietnamProvinces {

    record Entry(Province province, int weight) {
    }

    private VietnamProvinces() {
    }

    private static Entry e(String code, String name, boolean city, double lat, double lng, int weight) {
        return new Entry(new Province(code, name, city, lat, lng), weight);
    }

    static final List<Entry> ALL = List.of(
            e("HNI", "Thành phố Hà Nội", true, 21.0285, 105.8542, 10),
            e("HCM", "Thành phố Hồ Chí Minh", true, 10.7769, 106.7009, 12),
            e("HPG", "Thành phố Hải Phòng", true, 20.8449, 106.6881, 5),
            e("DNG", "Thành phố Đà Nẵng", true, 16.0544, 108.2022, 5),
            e("HUE", "Thành phố Huế", true, 16.4637, 107.5909, 3),
            e("CTO", "Thành phố Cần Thơ", true, 10.0452, 105.7469, 4),
            e("LCU", "Tỉnh Lai Châu", false, 22.3964, 103.4582, 1),
            e("DBN", "Tỉnh Điện Biên", false, 21.3860, 103.0230, 1),
            e("SLA", "Tỉnh Sơn La", false, 21.3256, 103.9188, 2),
            e("LSN", "Tỉnh Lạng Sơn", false, 21.8537, 106.7615, 2),
            e("QNH", "Tỉnh Quảng Ninh", false, 20.9599, 107.0425, 3),
            e("THA", "Tỉnh Thanh Hóa", false, 19.8067, 105.7852, 3),
            e("NAN", "Tỉnh Nghệ An", false, 18.6796, 105.6813, 3),
            e("HTH", "Tỉnh Hà Tĩnh", false, 18.3428, 105.9057, 2),
            e("CBG", "Tỉnh Cao Bằng", false, 22.6657, 106.2580, 1),
            e("TQG", "Tỉnh Tuyên Quang", false, 21.8236, 105.2140, 2),
            e("LCI", "Tỉnh Lào Cai", false, 21.7229, 104.9113, 2),
            e("TNN", "Tỉnh Thái Nguyên", false, 21.5942, 105.8482, 2),
            e("PTO", "Tỉnh Phú Thọ", false, 21.3227, 105.4020, 3),
            e("BNH", "Tỉnh Bắc Ninh", false, 21.2731, 106.1946, 3),
            e("HYN", "Tỉnh Hưng Yên", false, 20.6464, 106.0511, 3),
            e("NBH", "Tỉnh Ninh Bình", false, 20.2506, 105.9745, 3),
            e("QTI", "Tỉnh Quảng Trị", false, 17.4687, 106.6223, 2),
            e("QNG", "Tỉnh Quảng Ngãi", false, 15.1214, 108.8044, 2),
            e("GLI", "Tỉnh Gia Lai", false, 13.7820, 109.2196, 3),
            e("KHA", "Tỉnh Khánh Hòa", false, 12.2388, 109.1967, 3),
            e("LDG", "Tỉnh Lâm Đồng", false, 11.9404, 108.4583, 3),
            e("DLK", "Tỉnh Đắk Lắk", false, 12.6667, 108.0500, 3),
            e("DNI", "Tỉnh Đồng Nai", false, 10.9574, 106.8426, 4),
            e("TNH", "Tỉnh Tây Ninh", false, 10.5359, 106.4137, 3),
            e("VLG", "Tỉnh Vĩnh Long", false, 10.2537, 105.9722, 3),
            e("DTP", "Tỉnh Đồng Tháp", false, 10.3600, 106.3600, 3),
            e("CMU", "Tỉnh Cà Mau", false, 9.1769, 105.1524, 2),
            e("AGG", "Tỉnh An Giang", false, 10.0125, 105.0809, 3));
}
