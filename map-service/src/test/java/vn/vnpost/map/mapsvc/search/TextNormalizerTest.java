package vn.vnpost.map.mapsvc.search;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextNormalizerTest {

    @Test
    void removesVietnameseDiacritics() {
        assertThat(TextNormalizer.normalize("Bưu cục  Đà Nẵng")).isEqualTo("buu cuc da nang");
        assertThat(TextNormalizer.normalize("Nhà thuốc Hướng Dương")).isEqualTo("nha thuoc huong duong");
    }

    @Test
    void nullBecomesEmpty() {
        assertThat(TextNormalizer.normalize(null)).isEmpty();
    }
}
