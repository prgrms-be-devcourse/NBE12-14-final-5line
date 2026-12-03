package com.outpick.domain.member.service;

import com.outpick.domain.member.entity.Member;
import com.outpick.domain.member.repository.MemberRepository;
import com.outpick.domain.member.security.MemberPrincipal;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class SocialMemberService {
    private final MemberRepository members;
    private final MemberService memberService;
    private final com.outpick.domain.member.security.SocialUnlinkJobs unlinks;
    private final TransactionTemplate transaction;

    public SocialMemberService(MemberRepository members, MemberService memberService,
                               PlatformTransactionManager transactions, com.outpick.domain.member.security.SocialUnlinkJobs unlinks) {
        this.members = members;
        this.unlinks = unlinks;
        this.memberService = memberService;
        this.transaction = new TransactionTemplate(transactions);
    }

    public Member signIn(String provider, String subject, String nickname) {
        try {
            return transaction.execute(status -> members.findBySocialProviderAndSocialSubject(provider, subject)
                    .map(SocialMemberService::requireActive)
                    .orElseGet(() -> members.saveAndFlush(Member.createSocial(provider, subject, nickname))));
        } catch (DataIntegrityViolationException race) {
            // A parallel first login may have committed the same provider identity.
            return members.findBySocialProviderAndSocialSubject(provider, subject)
                    .map(SocialMemberService::requireActive).orElseThrow(() -> race);
        }
    }

    public boolean matches(MemberPrincipal principal, String provider, String subject) {
        return members.findBySocialProviderAndSocialSubject(provider, subject)
                .filter(member -> member.getId().equals(principal.memberId()) && "ACTIVE".equals(member.getStatus())
                        && member.getAuthVersion() == principal.authVersion()).isPresent();
    }

    public String withdraw(MemberPrincipal principal, String provider, String subject, String token, java.time.Instant expiry) {
        return transaction.execute(status -> {
            Member member = members.lockById(principal.memberId()).orElseThrow();
            requireActive(member);
            if (member.getAuthVersion() != principal.authVersion()
                    || !provider.equals(member.getSocialProvider()) || !subject.equals(member.getSocialSubject())) {
                throw new IllegalArgumentException("Social identity mismatch");
            }
            String job = unlinks.enqueue(provider, subject, token, expiry);
            memberService.deleteMember(member);
            return job;
        });
    }

    private static Member requireActive(Member member) {
        if (!"ACTIVE".equals(member.getStatus())) throw new IllegalArgumentException("Inactive member");
        return member;
    }
}
