package com.freshsave.food.service;

import com.freshsave.food.client.AdviceSoapClient;
import com.freshsave.food.client.AlertGrpcClient;
import com.freshsave.food.client.AlertOutcome;
import com.freshsave.food.dto.FoodCreationResponse;
import com.freshsave.food.dto.FoodRequest;
import com.freshsave.food.entity.Food;
import com.freshsave.food.entity.FoodCategory;
import com.freshsave.food.exception.ResourceNotFoundException;
import com.freshsave.food.repository.FoodRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FoodServiceTest {

    @Mock
    private FoodRepository foodRepository;
    @Mock
    private AlertGrpcClient alertClient;
    @Mock
    private AdviceSoapClient adviceClient;

    private FoodService foodService;

    @BeforeEach
    void setUp() {
        foodService = new FoodService(foodRepository, alertClient, adviceClient, 3);
        // Simule la base : save() renvoie l'aliment avec un id (1).
        lenient().when(foodRepository.save(any(Food.class))).thenAnswer(invocation -> {
            Food food = invocation.getArgument(0);
            ReflectionTestUtils.setField(food, "id", 1L);
            return food;
        });
    }

    private FoodRequest request(long daysFromToday) {
        return new FoodRequest("Lait", FoodCategory.DAIRY, 2, LocalDate.now().plusDays(daysFromToday));
    }

    // ---------- Regle J-3 (RM-01) ----------

    @ParameterizedTest(name = "expiration a J+{0} : une alerte est creee")
    @ValueSource(longs = {-2, 0, 1, 3})
    void create_withExpirationWithinThreshold_createsAlert(long days) {
        when(alertClient.createExpiryAlert(eq(1L), eq("Lait"), any(LocalDate.class)))
                .thenReturn(new AlertOutcome(AlertOutcome.CREATED, null));

        FoodCreationResponse response = foodService.create(request(days));

        assertThat(response.alertStatus()).isEqualTo("CREATED");
        assertThat(response.food().alertSyncPending()).isFalse();
        verify(alertClient).createExpiryAlert(eq(1L), eq("Lait"), any(LocalDate.class));
    }

    @ParameterizedTest(name = "expiration a J+{0} : aucune alerte")
    @ValueSource(longs = {4, 15})
    void create_withDistantExpiration_doesNotCreateAlert(long days) {
        FoodCreationResponse response = foodService.create(request(days));

        assertThat(response.alertStatus()).isEqualTo("NOT_REQUIRED");
        verifyNoInteractions(alertClient);
    }

    // ---------- Resilience (BNF-02) ----------

    @Test
    void create_whenAlertServiceDown_savesFoodAndMarksAlertPending() {
        when(alertClient.createExpiryAlert(any(), any(), any()))
                .thenReturn(new AlertOutcome(AlertOutcome.RETRY_SCHEDULED, null));

        FoodCreationResponse response = foodService.create(request(1));

        assertThat(response.alertStatus()).isEqualTo("RETRY_SCHEDULED");
        assertThat(response.food().alertSyncPending()).isTrue();
        // 1 sauvegarde initiale + 1 pour memoriser alertSyncPending = true
        verify(foodRepository, times(2)).save(any(Food.class));
    }

    @Test
    void create_whenAlertClientFailsUnexpectedly_stillReturnsFoodWithErrorStatus() {
        when(alertClient.createExpiryAlert(any(), any(), any()))
                .thenThrow(new IllegalStateException("boom"));

        FoodCreationResponse response = foodService.create(request(1));

        assertThat(response.alertStatus()).isEqualTo("ERROR");
        assertThat(response.food().id()).isEqualTo(1L);
        assertThat(response.food().alertSyncPending()).isFalse();
    }

    @Test
    void create_callsAdviceServiceWithFoodCategory() {
        foodService.create(request(10));

        verify(adviceClient).getAdviceByCategory("DAIRY");
    }

    // ---------- Consultation des aliments proches de la peremption ----------

    @Test
    void findExpiring_withNegativeDays_throwsIllegalArgument() {
        assertThatThrownBy(() -> foodService.findExpiring(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findExpiring_withoutDays_usesConfiguredThreshold() {
        foodService.findExpiring(null);

        verify(foodRepository)
                .findByExpirationDateLessThanEqualOrderByExpirationDateAsc(LocalDate.now().plusDays(3));
    }

    // ---------- Modification et suppression ----------

    @Test
    void update_unknownId_throwsResourceNotFound() {
        when(foodRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> foodService.update(99L, request(10)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void update_toDistantDate_clearsPendingAlertFlag() {
        Food existing = new Food();
        existing.setName("Lait");
        existing.setCategory(FoodCategory.DAIRY);
        existing.setQuantity(2);
        existing.setExpirationDate(LocalDate.now().plusDays(1));
        existing.setAlertSyncPending(true);
        ReflectionTestUtils.setField(existing, "id", 1L);
        when(foodRepository.findById(1L)).thenReturn(Optional.of(existing));

        var response = foodService.update(1L, request(20));

        assertThat(response.alertSyncPending()).isFalse();
        verifyNoInteractions(alertClient);
    }

    @Test
    void delete_unknownId_throwsResourceNotFound() {
        when(foodRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> foodService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- Conseils (facade SOAP) ----------

    @Test
    void getAdvice_withUnknownCategory_throwsIllegalArgument() {
        assertThatThrownBy(() -> foodService.getAdvice("PIZZA"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("PIZZA");
        verifyNoInteractions(adviceClient);
    }

    @Test
    void getAdvice_withBlankCategory_returnsAllAdvice() {
        foodService.getAdvice("  ");

        verify(adviceClient).getAllAdvice();
    }

    @Test
    void getAdvice_normalizesCategoryToUpperCase() {
        foodService.getAdvice(" dairy ");

        verify(adviceClient).getAdviceByCategory("DAIRY");
    }
}
