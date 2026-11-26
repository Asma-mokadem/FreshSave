package com.freshsave.alert.repository;

import com.freshsave.alert.entity.Alert;
import com.freshsave.alert.entity.AlertStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    Optional<Alert> findByFoodIdAndExpirationDateAndStatus(Long foodId, LocalDate expirationDate, AlertStatus status);

    List<Alert> findAllByOrderByExpirationDateAsc();

    List<Alert> findByStatusOrderByExpirationDateAsc(AlertStatus status);

    List<Alert> findByStatusAndExpirationDateLessThanEqualOrderByExpirationDateAsc(AlertStatus status, LocalDate limit);
}
