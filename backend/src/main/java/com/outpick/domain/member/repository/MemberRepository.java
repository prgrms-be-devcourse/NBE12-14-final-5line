package com.outpick.domain.member.repository;

import com.outpick.domain.member.entity.Member;
import com.outpick.domain.member.entity.MemberRole;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MemberRepository extends JpaRepository<Member, Long> {

    @org.springframework.data.jpa.repository.Modifying
    @Query(value="UPDATE correction_request SET reason='탈퇴한 회원의 제보입니다.', process_result_memo=NULL WHERE requester_id=:id", nativeQuery=true)
    void anonymizePlaceReports(@Param("id") Long id);

    boolean existsByEmail(String email);

    boolean existsByRole(MemberRole role);

    Optional<Member> findByEmail(String email);

    Optional<Member> findBySocialProviderAndSocialSubject(String provider, String subject);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m where m.email = :email")
    Optional<Member> findByEmailForUpdate(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m where m.id = :id")
    Optional<Member> lockById(@Param("id") long id);

    boolean existsByIdAndAuthVersionAndStatus(Long id, long authVersion, String status);
}
