package com.outpick.domain.member.repository;

import com.outpick.domain.member.entity.PasswordResetToken;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    @Query("select t.member.id from PasswordResetToken t where t.tokenHash = :hash")
    Optional<Long> ownerOf(@Param("hash") String hash);

    @Modifying(flushAutomatically = true)
    @Query("update PasswordResetToken t set t.usedAt = :now where t.member.id = :id and t.usedAt is null")
    int invalidateOutstanding(@Param("id") long id, @Param("now") LocalDateTime now);

    long countByMemberIdAndCreatedAtAfter(Long memberId, LocalDateTime after);

    @Modifying
    @Query("delete from PasswordResetToken token where token.member.id = :memberId")
    void deleteAllByMemberId(@Param("memberId") Long memberId);
}
