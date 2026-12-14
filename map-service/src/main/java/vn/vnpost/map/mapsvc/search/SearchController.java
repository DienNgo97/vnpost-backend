package vn.vnpost.map.mapsvc.search;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.vnpost.map.mapsvc.place.PlaceDtos.PlaceMarker;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final PlaceSearchService search;

    public SearchController(PlaceSearchService search) {
        this.search = search;
    }

    @GetMapping
    public List<PlaceMarker> search(@RequestParam("q") String q, @RequestParam(defaultValue = "20") int limit) {
        return search.search(q, Math.min(Math.max(limit, 1), 100));
    }
}
