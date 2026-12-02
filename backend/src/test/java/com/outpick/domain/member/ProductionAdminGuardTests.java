package com.outpick.domain.member;

import com.outpick.domain.member.config.ProductionAdminGuard;
import com.outpick.domain.member.entity.Member;
import com.outpick.domain.member.entity.MemberRole;
import com.outpick.domain.member.repository.MemberRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ProductionAdminGuardTests {
    @Test
    void bootGuardOnlyBlocksThePrivilegedDefault() {
        var rows = mock(MemberRepository.class);
        var encoder = mock(PasswordEncoder.class);
        var account = mock(Member.class);
        when(rows.findByEmail(anyString())).thenReturn(Optional.of(account));
        when(account.getRole()).thenReturn(MemberRole.USER, MemberRole.ADMIN);
        when(account.getPasswordHash()).thenReturn("fixture");
        when(encoder.matches(anyString(), eq("fixture"))).thenReturn(true);
        var guard = new ProductionAdminGuard(rows, encoder);
        guard.run(null);
        verifyNoInteractions(encoder);
        assertThatThrownBy(() -> guard.run(null)).isInstanceOf(IllegalStateException.class);
    }
}
