package com.outpick.domain.place.controller;

import com.outpick.domain.member.security.MemberPrincipal;
import com.outpick.domain.place.service.PlaceReportService;
import com.outpick.domain.place.service.PlaceReportService.Category;
import com.outpick.domain.place.service.PlaceReportService.Status;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class PlaceReportController {
    private final PlaceReportService service;
    public record Create(@NotNull Category category, @NotBlank @Size(max=2000) String description, @Size(max=1000) String sourceUrl) {}
    public record Process(@NotNull Status status, @Size(max=1000) String memo) {}
    private long member(Authentication auth) { return ((MemberPrincipal) auth.getPrincipal()).memberId(); }
    @PostMapping("/places/{placeId}/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@PathVariable @Positive long placeId, @Valid @RequestBody Create body, Authentication auth) {
        service.create(placeId,member(auth),body.category(),body.description(),body.sourceUrl());
    }
    @GetMapping("/members/me/place-reports")
    public Map<String,Object> mine(@RequestParam(defaultValue="0") @Min(0) @Max(100000) int page, Authentication auth) {
        return service.list(member(auth),false,null,page);
    }
    @GetMapping("/admin/place-reports")
    public Map<String,Object> admin(@RequestParam(required=false) Status status, @RequestParam(defaultValue="0") @Min(0) @Max(100000) int page, Authentication auth) {
        return service.list(member(auth),true,status,page);
    }
    @PatchMapping("/admin/place-reports/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void process(@PathVariable @Positive long id,@Valid @RequestBody Process body,Authentication auth) {
        service.process(member(auth),id,body.status(),body.memo());
    }
}
