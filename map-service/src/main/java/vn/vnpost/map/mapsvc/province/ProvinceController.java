package vn.vnpost.map.mapsvc.province;

import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/provinces")
public class ProvinceController {

    private final ProvinceQuery query;

    public ProvinceController(ProvinceQuery query) {
        this.query = query;
    }

    @GetMapping
    public List<ProvinceDto> list() {
        return query.all();
    }

    public record ProvinceDto(String code, String name, boolean city, double centerLat, double centerLng)
            implements java.io.Serializable {
    }

    @Service
    public static class ProvinceQuery {

        private final ProvinceRepository repository;

        public ProvinceQuery(ProvinceRepository repository) {
            this.repository = repository;
        }

        @Cacheable("provinces")
        public List<ProvinceDto> all() {
            return repository.findAll(Sort.by("name")).stream()
                    .map(p -> new ProvinceDto(p.getCode(), p.getName(), p.isCity(), p.getCenterLat(), p.getCenterLng()))
                    .toList();
        }
    }
}
