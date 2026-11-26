package com.freshsave.alert.service;

import com.freshsave.alert.entity.Alert;
import com.freshsave.alert.entity.AlertStatus;
import com.freshsave.alert.repository.AlertRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
public class AlertDomainService {

    private final AlertRepository alertRepository;

    public AlertDomainService(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    /** Resultat de la creation : l'alerte et un indicateur de doublon. */
    public record CreationResult(Alert alert, boolean duplicatePrevented) {
    }

    @Transactional
    public CreationResult createExpiryAlert(long foodId, String foodName, String expirationDateText, int thresholdDays) {
        if (foodId <= 0) {
            throw new IllegalArgumentException("food_id doit etre superieur a 0");
        }
        if (foodName == null || foodName.isBlank()) {
            throw new IllegalArgumentException("food_name est obligatoire");
        }
        LocalDate expirationDate = parseDate(expirationDateText);

        Optional<Alert> existing = alertRepository
                .findByFoodIdAndExpirationDateAndStatus(foodId, expirationDate, AlertStatus.PENDING);
        if (existing.isPresent()) {
            return new CreationResult(existing.get(), true);
        }

        long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), expirationDate);
        Alert alert = new Alert();
        alert.setFoodId(foodId);
        alert.setFoodName(foodName.trim());
        alert.setExpirationDate(expirationDate);
        alert.setAlertDate(LocalDate.now());
        alert.setStatus(AlertStatus.PENDING);
        alert.setMessage(buildMessage(foodName.trim(), daysLeft));
        return new CreationResult(alertRepository.save(alert), false);
    }

    @Transactional(readOnly = true)
    public List<Alert> findAlerts(boolean onlyPending) {
        if (onlyPending) {
            return alertRepository.findByStatusOrderByExpirationDateAsc(AlertStatus.PENDING);
        }
        return alertRepository.findAllByOrderByExpirationDateAsc();
    }

    @Transactional(readOnly = true)
    public List<Alert> findUrgentAlerts(int maxDaysRemaining) {
        if (maxDaysRemaining < 0) {
            throw new IllegalArgumentException("max_days_remaining doit etre superieur ou egal a 0");
        }
        LocalDate limit = LocalDate.now().plusDays(maxDaysRemaining);
        return alertRepository.findByStatusAndExpirationDateLessThanEqualOrderByExpirationDateAsc(
                AlertStatus.PENDING, limit);
    }

    private LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("expiration_date est obligatoire (format YYYY-MM-DD)");
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("expiration_date invalide : utilisez le format YYYY-MM-DD");
        }
    }

    private String buildMessage(String foodName, long daysLeft) {
        if (daysLeft < 0) {
            return foodName + " est perime depuis " + Math.abs(daysLeft) + " jour(s)";
        }
        if (daysLeft == 0) {
            return foodName + " expire aujourd'hui";
        }
        return foodName + " expire dans " + daysLeft + " jour(s)";
    }
}
