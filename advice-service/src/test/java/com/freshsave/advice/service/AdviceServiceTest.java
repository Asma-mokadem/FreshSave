package com.freshsave.advice.service;

import com.freshsave.advice.entity.Advice;
import com.freshsave.advice.exception.InvalidCategorySoapException;
import com.freshsave.advice.repository.AdviceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdviceServiceTest {

    @Mock
    private AdviceRepository adviceRepository;

    private AdviceService service;

    @BeforeEach
    void setUp() {
        service = new AdviceService(adviceRepository);
    }

    private Advice advice(long id, String category) {
        Advice advice = new Advice();
        advice.setFoodCategory(category);
        advice.setTitle("Titre " + category);
        advice.setDescription("Description " + category);
        ReflectionTestUtils.setField(advice, "id", id);
        return advice;
    }

    // ---------- Categories valides (RM-03) ----------

    @ParameterizedTest(name = "categorie {0} acceptee")
    @ValueSource(strings = {"DAIRY", "MEAT_FISH", "VEGETABLES_FRUITS", "COOKED_MEALS", "BEVERAGES", "OTHER"})
    void findByCategory_validCategory_returnsAdviceFromRepository(String category) {
        when(adviceRepository.findByFoodCategoryOrderByIdAsc(category))
                .thenReturn(List.of(advice(1L, category)));

        List<Advice> result = service.findByCategory(category);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getFoodCategory()).isEqualTo(category);
    }

    @Test
    void findByCategory_normalizesCaseAndSpaces() {
        when(adviceRepository.findByFoodCategoryOrderByIdAsc("DAIRY"))
                .thenReturn(List.of(advice(1L, "DAIRY")));

        List<Advice> result = service.findByCategory("  dairy ");

        assertThat(result).hasSize(1);
        verify(adviceRepository).findByFoodCategoryOrderByIdAsc("DAIRY");
    }

    // ---------- Categories refusees (SOAP Fault cote endpoint) ----------

    @ParameterizedTest(name = "categorie vide [{0}] refusee")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void findByCategory_blankCategory_throwsInvalidCategory(String category) {
        assertThatThrownBy(() -> service.findByCategory(category))
                .isInstanceOf(InvalidCategorySoapException.class)
                .hasMessageContaining("vide");
        verifyNoInteractions(adviceRepository);
    }

    @ParameterizedTest(name = "categorie [{0}] refusee")
    @ValueSource(strings = {"PIZZA", "DAIRY2", "MEAT FISH"})
    void findByCategory_unknownCategory_throwsInvalidCategory(String category) {
        assertThatThrownBy(() -> service.findByCategory(category))
                .isInstanceOf(InvalidCategorySoapException.class)
                .hasMessageContaining("inconnue");
        verifyNoInteractions(adviceRepository);
    }

    // ---------- Tous les conseils ----------

    @Test
    void findAll_returnsEverythingFromRepository() {
        when(adviceRepository.findAllByOrderByIdAsc())
                .thenReturn(List.of(advice(1L, "DAIRY"), advice(2L, "MEAT_FISH")));

        assertThat(service.findAll()).hasSize(2);
    }
}
