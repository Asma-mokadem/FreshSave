package com.freshsave.food.service;

import com.freshsave.food.dto.FoodRequest;
import com.freshsave.food.dto.FoodResponse;
import com.freshsave.food.entity.Food;
import com.freshsave.food.exception.ResourceNotFoundException;
import com.freshsave.food.repository.FoodRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class FoodService {

    private final FoodRepository foodRepository;
    private final int thresholdDays;

    public FoodService(FoodRepository foodRepository,
                       @Value("${freshsave.alert.threshold-days:3}") int thresholdDays) {
        this.foodRepository = foodRepository;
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

    @Transactional
    public FoodResponse create(FoodRequest request) {
        Food food = new Food();
        apply(food, request);
        return FoodResponse.from(foodRepository.save(food));
    }

    @Transactional
    public FoodResponse update(Long id, FoodRequest request) {
        Food food = getEntity(id);
        apply(food, request);
        return FoodResponse.from(foodRepository.save(food));
    }

    @Transactional
    public void delete(Long id) {
        Food food = getEntity(id);
        foodRepository.delete(food);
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
