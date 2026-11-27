package com.freshsave.food.service;

import com.freshsave.food.client.AdviceSoapClient;
import com.freshsave.food.client.AlertGrpcClient;
import com.freshsave.food.client.AlertOutcome;
import com.freshsave.food.dto.AdviceResponse;
import com.freshsave.food.dto.AlertResponse;
import com.freshsave.food.dto.FoodCreationResponse;
import com.freshsave.food.dto.FoodRequest;
import com.freshsave.food.dto.FoodResponse;
import com.freshsave.food.entity.Food;
import com.freshsave.food.entity.FoodCategory;
import com.freshsave.food.exception.ResourceNotFoundException;
import com.freshsave.food.repository.FoodRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class FoodService {

    private static final Logger log = LoggerFactory.getLogger(FoodService.class);

    private static final String NOT_REQUIRED = "NOT_REQUIRED";
    private static final String ERROR = "ERROR";

    private final FoodRepository foodRepository;
    private final AlertGrpcClient alertClient;
    private final AdviceSoapClient adviceClient;
    private final int thresholdDays;

    public FoodService(FoodRepository foodRepository,
                       AlertGrpcClient alertClient,
                       AdviceSoapClient adviceClient,
                       @Value("${freshsave.alert.threshold-days:3}") int thresholdDays) {
        this.foodRepository = foodRepository;
        this.alertClient = alertClient;
        this.adviceClient = adviceClient;
        this.thresholdDays = thresholdDays;
    }

    @Transactional(readOnly = true)
    public List<FoodResponse> findAll() {
        return foodRepository.findAllByOrderByExpirationDateAsc().stream()
                .map(FoodResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public FoodResponse findById(Long id) {
        return FoodResponse.from(getEntity(id));
    }

    @Transactional(readOnly = true)
    public List<FoodResponse> findExpiring(Integer days) {
        int effectiveDays = (days == null) ? thresholdDays : days;
        if (effectiveDays < 0) {
            throw new IllegalArgumentException("Le parametre days doit etre superieur ou egal a 0");
        }
        LocalDate limit = LocalDate.now().plusDays(effectiveDays);
        return foodRepository.findByExpirationDateLessThanEqualOrderByExpirationDateAsc(limit).stream()
                .map(FoodResponse::from)
                .toList();
    }

    /** Volontairement sans @Transactional : l'aliment est enregistre avant les appels distants. */
    public FoodCreationResponse create(FoodRequest request) {
        Food food = new Food();
        apply(food, request);
        Food saved = foodRepository.save(food);

        SyncResult sync = syncAlert(saved);
        List<AdviceResponse> advice = adviceClient.getAdviceByCategory(saved.getCategory().name());
        return new FoodCreationResponse(FoodResponse.from(sync.food()), sync.alertStatus(), advice);
    }

    /** Volontairement sans @Transactional (meme raison que create). */
    public FoodResponse update(Long id, FoodRequest request) {
        Food food = getEntity(id);
        apply(food, request);
        Food saved = foodRepository.save(food);
        return FoodResponse.from(syncAlert(saved).food());
    }

    @Transactional
    public void delete(Long id) {
        Food food = getEntity(id);
        foodRepository.delete(food);
    }

    public List<AlertResponse> getAlerts(boolean onlyPending) {
        return alertClient.getAlerts(onlyPending);
    }

    public List<AdviceResponse> getAdvice(String category) {
        if (category == null || category.isBlank()) {
            return adviceClient.getAllAdvice();
        }
        String normalized = category.trim().toUpperCase();
        try {
            FoodCategory.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Categorie inconnue : " + category);
        }
        return adviceClient.getAdviceByCategory(normalized);
    }

    private record SyncResult(Food food, String alertStatus) {
    }

    /** Applique la regle J-3 : cree l'alerte si besoin et memorise l'etat de synchronisation. */
    private SyncResult syncAlert(Food food) {
        boolean alertNeeded = !food.getExpirationDate().isAfter(LocalDate.now().plusDays(thresholdDays));
        if (!alertNeeded) {
            if (food.isAlertSyncPending()) {
                food.setAlertSyncPending(false);
                food = foodRepository.save(food);
            }
            return new SyncResult(food, NOT_REQUIRED);
        }

        String status;
        try {
            status = alertClient.createExpiryAlert(food.getId(), food.getName(), food.getExpirationDate()).status();
        } catch (RuntimeException e) {
            log.error("Echec inattendu de l'appel a Alert Service pour l'aliment {}", food.getId(), e);
            status = ERROR;
        }

        boolean pending = AlertOutcome.RETRY_SCHEDULED.equals(status);
        if (food.isAlertSyncPending() != pending) {
            food.setAlertSyncPending(pending);
            food = foodRepository.save(food);
        }
        return new SyncResult(food, status);
    }

    private Food getEntity(Long id) {
        return foodRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aliment introuvable avec l'id " + id));
    }

    private void apply(Food food, FoodRequest request) {
        food.setName(request.name().trim());
        food.setCategory(request.category());
        food.setQuantity(request.quantity());
        food.setExpirationDate(request.expirationDate());
    }
}
