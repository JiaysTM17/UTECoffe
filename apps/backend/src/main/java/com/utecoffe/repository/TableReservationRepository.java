package com.utecoffe.repository;

import com.utecoffe.entity.TableReservation;
import com.utecoffe.enums.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TableReservationRepository extends JpaRepository<TableReservation, Long> {
    List<TableReservation> findByUserIdOrderByReservationTimeDesc(Long userId);
    List<TableReservation> findByStoreIdAndStatus(Long storeId, ReservationStatus status);
    List<TableReservation> findByStoreId(Long storeId);

    List<TableReservation> findByStatusAndReservationTimeBefore(ReservationStatus status, LocalDateTime cutoff);

    boolean existsByStoreTableIdAndStatusAndIdNot(Long tableId, ReservationStatus status, Long id);

    @Query("SELECT r FROM TableReservation r LEFT JOIN FETCH r.store LEFT JOIN FETCH r.storeTable ORDER BY r.id DESC")
    List<TableReservation> findAllWithDetails();

    @Query("SELECT r FROM TableReservation r " +
           "WHERE r.store.id = :storeId " +
           "AND r.status NOT IN (com.utecoffe.enums.ReservationStatus.CANCELLED, com.utecoffe.enums.ReservationStatus.COMPLETED) " +
           "AND r.reservationTime BETWEEN :windowStart AND :windowEnd")
    List<TableReservation> findOverlappingActiveReservations(
            @Param("storeId") Long storeId,
            @Param("windowStart") LocalDateTime windowStart,
            @Param("windowEnd") LocalDateTime windowEnd);

    @Query("SELECT COUNT(r) > 0 FROM TableReservation r " +
           "WHERE r.storeTable.id = :tableId " +
           "AND r.status NOT IN (com.utecoffe.enums.ReservationStatus.CANCELLED, com.utecoffe.enums.ReservationStatus.COMPLETED) " +
           "AND r.reservationTime BETWEEN :windowStart AND :windowEnd")
    boolean existsOverlappingActiveForTable(
            @Param("tableId") Long tableId,
            @Param("windowStart") LocalDateTime windowStart,
            @Param("windowEnd") LocalDateTime windowEnd);
}
