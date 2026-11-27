package com.freshsave.food.service;

import com.freshsave.food.client.AlertGrpcClient;
import com.freshsave.food.client.AlertOutcome;
import com.freshsave.food.entity.Food;
import com.freshsave.food.repository.FoodRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AlertRetryScheduler {

    private static final Logger log = LoggerFactory.getLogger(AlertRetryScheduler.class);

    private final FoodRepository foodRepository;
    private final AlertGrpcClient alertClient;

    public AlertRetryScheduler(FoodRepository foodRepository, AlertGrpcClient alertClient) {
        this.foodRepository = foodRepository;
        this.alertClient = alertClient;
    }

    @Scheduled(fixedDelayString = "${freshsave.alert.retry-delay-ms}",
               initialDelayString = "${freshsave.alert.retry-delay-ms}")
    public void retryPendingAlerts() {
        List<Food> pending = foodRepository.findByAlertSyncPendingTrue();
        if (pending.isEmpty()) {
            return;
        }
        log.info("Rattrapage des alertes : {} aliment(s) en attente", pending.size());
        for (Food food : pending) {
            try {
                AlertOutcome outcome = alertClient.createExpiryAlert(
                        food.getId(), food.getName(), food.getExpirationDate());
                if (!AlertOutcome.RETRY_SCHEDULED.equals(outcome.status())) {
                    food.setAlertSyncPending(false);
                    foodRepository.save(food);
                    log.info("Alerte synchronisee pour l'aliment {} ({})", food.getId(), outcome.status());
                }
            } catch (RuntimeException e) {
                log.warn("Rattrapage impossible pour l'aliment {} : {}", food.getId(), e.getMessage());
            }
        }
    }
}
