package com.freshsave.food.controller;

import com.freshsave.food.dto.AdviceResponse;
import com.freshsave.food.dto.AlertResponse;
import com.freshsave.food.dto.FoodCreationResponse;
import com.freshsave.food.dto.FoodRequest;
import com.freshsave.food.dto.FoodResponse;
import com.freshsave.food.service.FoodService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/foods")
public class FoodController {

    private final FoodService foodService;

    public FoodController(FoodService foodService) {
        this.foodService = foodService;
    }

    @GetMapping
    public List<FoodResponse> getAll() {
        return foodService.findAll();
    }

    @GetMapping("/expiring")
    public List<FoodResponse> getExpiring(@RequestParam(required = false) Integer days) {
        return foodService.findExpiring(days);
    }

    /** Facade REST : interroge Alert Service en gRPC. */
    @GetMapping("/alerts")
    public List<AlertResponse> getAlerts(@RequestParam(defaultValue = "false") boolean onlyPending) {
        return foodService.getAlerts(onlyPending);
    }

    /** Facade REST : interroge Advice Service en SOAP. */
    @GetMapping("/advice")
    public List<AdviceResponse> getAdvice(@RequestParam(required = false) String category) {
        return foodService.getAdvice(category);
    }

    @GetMapping("/{id}")
    public FoodResponse getById(@PathVariable Long id) {
        return foodService.findById(id);
    }

    @PostMapping
    public ResponseEntity<FoodCreationResponse> create(@Valid @RequestBody FoodRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(foodService.create(request));
    }

    @PutMapping("/{id}")
    public FoodResponse update(@PathVariable Long id, @Valid @RequestBody FoodRequest request) {
        return foodService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        foodService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
