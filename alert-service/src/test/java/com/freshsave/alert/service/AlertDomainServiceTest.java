package com.freshsave.alert.service;

import com.freshsave.alert.entity.Alert;
import com.freshsave.alert.entity.AlertStatus;
import com.freshsave.alert.repository.AlertRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertDomainServiceTest {

    @Mock
    private AlertRepository alertRepository;

    private AlertDomainService service;

    @BeforeEach
    void setUp() {
        service = new AlertDomainService(alertRepository);
    }

    /** Simule la base : save() attribue l'id 1 a l'alerte. */
    private void stubSave() {
        when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> {
            Alert alert = invocation.getArgument(0);
            ReflectionTestUtils.setField(alert, "id", 1L);
            return alert;
        });
    }

    private String dateIn(long days) {
        return LocalDate.now().plusDays(days).toString();
    }

    // ---------- Creation ----------

    @Test
    void create_newAlert_savesPendingAlertWithMessage() {
        stubSave();

        AlertDomainService.CreationResult result = service.createExpiryAlert(1L, "Lait", dateIn(2), 3);

        assertThat(result.duplicatePrevented()).isFalse();
        assertThat(result.alert().getStatus()).isEqualTo(AlertStatus.PENDING);
        assertThat(result.alert().getFoodId()).isEqualTo(1L);
        assertThat(result.alert().getFoodName()).isEqualTo("Lait");
        assertThat(result.alert().getMessage()).isEqualTo("Lait expire dans 2 jour(s)");
        assertThat(result.alert().getAlertDate()).isEqualTo(LocalDate.now());
        verify(alertRepository).save(any(Alert.class));
    }

    @Test
    void create_existingPendingAlert_returnsDuplicateWithoutSaving() {
        Alert existing = new Alert();
        existing.setFoodId(1L);
        existing.setStatus(AlertStatus.PENDING);
        ReflectionTestUtils.setField(existing, "id", 7L);
        LocalDate date = LocalDate.now().plusDays(2);
        when(alertRepository.findByFoodIdAndExpirationDateAndStatus(1L, date, AlertStatus.PENDING))
                .thenReturn(Optional.of(existing));

        AlertDomainService.CreationResult result = service.createExpiryAlert(1L, "Lait", date.toString(), 3);

        assertThat(result.duplicatePrevented()).isTrue();
        assertThat(result.alert().getId()).isEqualTo(7L);
        verify(alertRepository, never()).save(any(Alert.class));
    }

    @Test
    void create_expiringToday_usesTodayMessage() {
        stubSave();

        AlertDomainService.CreationResult result = service.createExpiryAlert(1L, "Lait", dateIn(0), 3);

        assertThat(result.alert().getMessage()).isEqualTo("Lait expire aujourd'hui");
    }

    @Test
    void create_alreadyExpired_usesExpiredMessage() {
        stubSave();

        AlertDomainService.CreationResult result = service.createExpiryAlert(1L, "Lait", dateIn(-3), 3);

        assertThat(result.alert().getMessage()).isEqualTo("Lait est perime depuis 3 jour(s)");
    }

    // ---------- Validations ----------

    @ParameterizedTest(name = "food_id = {0} est refuse")
    @ValueSource(longs = {0, -5})
    void create_invalidFoodId_throwsIllegalArgument(long foodId) {
        assertThatThrownBy(() -> service.createExpiryAlert(foodId, "Lait", dateIn(2), 3))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("food_id");
        verify(alertRepository, never()).save(any(Alert.class));
    }

    @ParameterizedTest(name = "food_name = [{0}] est refuse")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void create_blankFoodName_throwsIllegalArgument(String foodName) {
        assertThatThrownBy(() -> service.createExpiryAlert(1L, foodName, dateIn(2), 3))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("food_name");
    }

    @ParameterizedTest(name = "date vide [{0}] est refusee")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void create_blankDate_throwsIllegalArgument(String date) {
        assertThatThrownBy(() -> service.createExpiryAlert(1L, "Lait", date, 3))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("expiration_date");
    }

    @ParameterizedTest(name = "date [{0}] est refusee")
    @ValueSource(strings = {"pas-une-date", "26/11/2026", "2026-13-45"})
    void create_malformedDate_throwsIllegalArgument(String date) {
        assertThatThrownBy(() -> service.createExpiryAlert(1L, "Lait", date, 3))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("YYYY-MM-DD");
    }

    // ---------- Consultation ----------

    @Test
    void findAlerts_onlyPending_usesPendingQuery() {
        when(alertRepository.findByStatusOrderByExpirationDateAsc(AlertStatus.PENDING))
                .thenReturn(List.of(new Alert()));

        assertThat(service.findAlerts(true)).hasSize(1);
        verify(alertRepository, never()).findAllByOrderByExpirationDateAsc();
    }

    @Test
    void findAlerts_all_usesFullQuery() {
        when(alertRepository.findAllByOrderByExpirationDateAsc())
                .thenReturn(List.of(new Alert(), new Alert()));

        assertThat(service.findAlerts(false)).hasSize(2);
        verify(alertRepository, never()).findByStatusOrderByExpirationDateAsc(any());
    }

    @Test
    void findUrgentAlerts_negativeDays_throwsIllegalArgument() {
        assertThatThrownBy(() -> service.findUrgentAlerts(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findUrgentAlerts_usesPendingStatusAndDateLimit() {
        service.findUrgentAlerts(3);

        verify(alertRepository).findByStatusAndExpirationDateLessThanEqualOrderByExpirationDateAsc(
                AlertStatus.PENDING, LocalDate.now().plusDays(3));
    }
}
