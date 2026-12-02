package com.outpick.domain.member.config;

import com.outpick.domain.member.entity.MemberRole;
import com.outpick.domain.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** 공개된 개발용 비밀번호를 유지한 운영 실행을 차단합니다. 계정과 사용자 데이터는 변경하지 않습니다. */
@Component
@Profile("prod")
@RequiredArgsConstructor
public class ProductionAdminGuard implements ApplicationRunner {
    private final MemberRepository members;
    private final PasswordEncoder passwords;

    @Override
    public void run(ApplicationArguments args) {
        members.findByEmail("admin@example.com").filter(member -> member.getRole() == MemberRole.ADMIN).ifPresent(member -> {
            if (passwords.matches("12341234", member.getPasswordHash())) {
                throw new IllegalStateException("개발용 기본 계정의 비밀번호를 변경한 뒤 운영 프로필을 실행해 주세요.");
            }
        });
    }
}
