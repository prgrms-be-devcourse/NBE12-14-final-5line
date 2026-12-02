package com.outpick.domain.place.controller;

import com.outpick.domain.place.repository.PlaceSearchRepository;
import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

@RestController
public class PlaceSitemapController {
    private final PlaceSearchRepository places;
    private final String origin;

    public PlaceSitemapController(PlaceSearchRepository places,
            @Value("${APP_PUBLIC_ORIGIN:https://outpick.chocobe.shop}") URI publicOrigin) {
        this.places = places;
        this.origin = HtmlUtils.htmlEscape(publicOrigin.resolve("/").toString());
    }

    @GetMapping("/places/{placeId}/publication")
    public ResponseEntity<Void> publication(@org.springframework.web.bind.annotation.PathVariable long placeId) {
        return ResponseEntity.status(places.isIndexable(placeId) ? 204 : 404)
                .cacheControl(CacheControl.noStore()).build();
    }

    @GetMapping(value = "/places/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    @Transactional(readOnly = true)
    public ResponseEntity<String> sitemap() {
        var xml = new StringBuilder("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">");
        appendUrl(xml, "");
        appendUrl(xml, "explore/");
        for (long id : places.indexablePlaceIds()) appendUrl(xml, "places/p/" + id + "/");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(xml.append("</urlset>").toString());
    }

    private void appendUrl(StringBuilder xml, String path) {
        xml.append("<url><loc>").append(origin).append(path).append("</loc></url>");
    }
}
