package com.freshsave.food.repository;

import com.freshsave.food.entity.Food;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface FoodRepository extends JpaRepository<Food, Long> {

    List<Food> findAllByOrderByExpirationDateAsc();

    List<Food> findByExpirationDateLessThanEqualOrderByExpirationDateAsc(LocalDate limit);

    List<Food> findByAlertSyncPendingTrue();
}
