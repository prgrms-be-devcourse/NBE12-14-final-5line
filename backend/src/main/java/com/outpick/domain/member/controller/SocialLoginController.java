package com.outpick.domain.member.controller;

import com.outpick.domain.member.security.MemberPrincipal;
import com.outpick.domain.member.security.SocialLogin;
import com.outpick.domain.member.service.MemberService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/auth/social")
public class SocialLoginController {
    private final SocialLogin social;
    private final MemberService members;

    public SocialLoginController(SocialLogin social, MemberService members) {
        this.social = social;
        this.members = members;
    }

    @GetMapping("/providers")
    public List<String> providers(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return social.providers();
    }

    @PostMapping("/withdraw/confirm")
    public Map<String, Boolean> completeWithdrawal(HttpServletRequest request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        try {
            return Map.of("providerUnlinked", social.completeWithdrawal(request, response));
        } catch (IllegalArgumentException | java.util.NoSuchElementException failure) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }

    @PostMapping("/withdraw")
    public Map<String, String> withdraw(@AuthenticationPrincipal MemberPrincipal principal, HttpServletRequest request,
                                        HttpServletResponse response) {
        String provider = members.findActiveMember(principal.memberId()).getSocialProvider();
        if (provider == null || !social.providers().contains(provider)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        response.setHeader("Cache-Control", "no-store");
        return Map.of("path", social.prepareWithdrawal(request, principal, provider));
    }
}
