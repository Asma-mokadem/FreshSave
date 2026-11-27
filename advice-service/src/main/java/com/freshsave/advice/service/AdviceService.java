package com.freshsave.advice.service;

import com.freshsave.advice.entity.Advice;
import com.freshsave.advice.exception.InvalidCategorySoapException;
import com.freshsave.advice.repository.AdviceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class AdviceService {

    private static final Set<String> VALID_CATEGORIES = Set.of(
            "DAIRY", "MEAT_FISH", "VEGETABLES_FRUITS", "COOKED_MEALS", "BEVERAGES", "OTHER");

    private final AdviceRepository adviceRepository;

    public AdviceService(AdviceRepository adviceRepository) {
        this.adviceRepository = adviceRepository;
    }

    @Transactional(readOnly = true)
    public List<Advice> findByCategory(String category) {
        if (category == null || category.isBlank()) {
            throw new InvalidCategorySoapException("La categorie est vide");
        }
        String normalized = category.trim().toUpperCase();
        if (!VALID_CATEGORIES.contains(normalized)) {
            throw new InvalidCategorySoapException("Categorie inconnue : " + category);
        }
        return adviceRepository.findByFoodCategoryOrderByIdAsc(normalized);
    }

    @Transactional(readOnly = true)
    public List<Advice> findAll() {
        return adviceRepository.findAllByOrderByIdAsc();
    }
}
