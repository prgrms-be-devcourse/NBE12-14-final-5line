package com.outpick.domain.place.controller;
import com.outpick.domain.member.security.MemberPrincipal;
import com.outpick.domain.place.service.RecommendationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController
@RequiredArgsConstructor
public class RecommendationController {
    private final RecommendationService service;
    public record InterestRequest(@NotNull @Size(max=6) List<@NotNull @Positive Long> categoryIds) {}
    private Long id(Authentication auth){return auth!=null&&auth.getPrincipal() instanceof MemberPrincipal p?p.memberId():null;}
    @GetMapping("/members/me/interests")
    public RecommendationService.Interests interests(Authentication auth){return service.interests(id(auth));}
    @PutMapping("/members/me/interests")
    public RecommendationService.Interests save(@Valid @RequestBody InterestRequest body,Authentication auth){return service.save(id(auth),body.categoryIds());}
    @GetMapping("/places/recommendations")
    public Map<String,Object> recommend(Authentication auth,@RequestParam(required=false) @DecimalMin("-90") @DecimalMax("90") Double latitude,
       @RequestParam(required=false) @DecimalMin("-180") @DecimalMax("180") Double longitude,
       @RequestParam(defaultValue="10") @Min(1) @Max(30) int limit,@RequestParam(required=false) @Positive Long categoryId){
       return service.recommend(id(auth),latitude,longitude,limit,categoryId);
    }
}
