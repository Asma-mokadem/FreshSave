package com.freshsave.advice.repository;

import com.freshsave.advice.entity.Advice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdviceRepository extends JpaRepository<Advice, Long> {

    List<Advice> findByFoodCategoryOrderByIdAsc(String foodCategory);

    List<Advice> findAllByOrderByIdAsc();
}
