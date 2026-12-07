package com.outpick.domain.place.repository;

import com.outpick.domain.place.entity.PlaceReport;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface PlaceReportRepository extends JpaRepository<PlaceReport, Long> {
    @org.springframework.data.jpa.repository.Query(value = """
            SELECT r.* FROM correction_request r JOIN place_report_receipt k
            ON r.correction_request_id = k.correction_request_id
            WHERE k.requester_id = :memberId AND k.request_key = :requestId
            """, nativeQuery = true)
    Optional<PlaceReport> findByReceipt(long memberId, String requestId);
    long countByRequesterIdAndCreatedAtAfter(long memberId, java.time.LocalDateTime cutoff);

    Optional<PlaceReport> findFirstByPlaceIdAndRequesterIdAndStatusAndReasonOrderByIdDesc(
            long placeId, long requesterId, PlaceReport.Status status, String reason);

    @EntityGraph(attributePaths = "place")
    Page<PlaceReport> findByRequesterIdOrderByIdDesc(long requesterId, Pageable pageable);

    @EntityGraph(attributePaths = "place")
    Optional<PlaceReport> findByIdAndRequesterId(long id, long requesterId);

    @EntityGraph(attributePaths = "place")
    Page<PlaceReport> findAllByOrderByIdDesc(Pageable pageable);

    @EntityGraph(attributePaths = "place")
    Page<PlaceReport> findByStatusOrderByIdDesc(PlaceReport.Status status, Pageable pageable);

    long countByStatus(PlaceReport.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PlaceReport> findLockedById(long id);
}
