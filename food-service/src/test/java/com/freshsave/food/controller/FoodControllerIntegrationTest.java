package com.freshsave.food.controller;

import com.freshsave.food.dto.AdviceResponse;
import com.freshsave.food.dto.AlertResponse;
import com.freshsave.food.dto.FoodCreationResponse;
import com.freshsave.food.dto.FoodRequest;
import com.freshsave.food.dto.FoodResponse;
import com.freshsave.food.entity.FoodCategory;
import com.freshsave.food.exception.RemoteServiceUnavailableException;
import com.freshsave.food.exception.ResourceNotFoundException;
import com.freshsave.food.service.FoodService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FoodController.class)
class FoodControllerIntegrationTest {

    private static final String VALID_BODY =
            "{\"name\":\"Lait\",\"category\":\"DAIRY\",\"quantity\":2,\"expirationDate\":\"2026-12-01\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FoodService foodService;

    private FoodResponse sampleFood() {
        return new FoodResponse(1L, "Lait", FoodCategory.DAIRY, 2,
                LocalDate.now().plusDays(2), 2, false, null, null);
    }

    @Test
    void getAll_returns200WithList() throws Exception {
        when(foodService.findAll()).thenReturn(List.of(sampleFood()));

        mockMvc.perform(get("/api/v1/foods"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Lait"))
                .andExpect(jsonPath("$[0].daysRemaining").value(2));
    }

    @Test
    void getById_unknownId_returns404WithJsonError() throws Exception {
        when(foodService.findById(999L))
                .thenThrow(new ResourceNotFoundException("Aliment introuvable avec l'id 999"));

        mockMvc.perform(get("/api/v1/foods/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Aliment introuvable avec l'id 999"));
    }

    @Test
    void getById_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/foods/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void post_validBody_returns201WithAlertStatusAndAdvice() throws Exception {
        FoodCreationResponse created = new FoodCreationResponse(sampleFood(), "CREATED",
                List.of(new AdviceResponse(1L, "DAIRY", "Produits laitiers au frais", "Conservez au frais")));
        when(foodService.create(any(FoodRequest.class))).thenReturn(created);

        mockMvc.perform(post("/api/v1/foods")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alertStatus").value("CREATED"))
                .andExpect(jsonPath("$.food.name").value("Lait"))
                .andExpect(jsonPath("$.advice[0].foodCategory").value("DAIRY"));
    }

    @Test
    void post_invalidNameAndQuantity_returns400WithTwoDetails() throws Exception {
        String body = "{\"name\":\"A\",\"category\":\"DAIRY\",\"quantity\":0,\"expirationDate\":\"2026-12-01\"}";

        mockMvc.perform(post("/api/v1/foods")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Donnees invalides"))
                .andExpect(jsonPath("$.details", hasSize(2)));
    }

    @Test
    void post_badDateFormat_returns400() throws Exception {
        String body = "{\"name\":\"Yaourt\",\"category\":\"DAIRY\",\"quantity\":3,\"expirationDate\":\"26/11/2026\"}";

        mockMvc.perform(post("/api/v1/foods")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void post_unknownCategory_returns400() throws Exception {
        String body = "{\"name\":\"Pizza\",\"category\":\"PIZZA\",\"quantity\":1,\"expirationDate\":\"2026-12-01\"}";

        mockMvc.perform(post("/api/v1/foods")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void put_validBody_returns200() throws Exception {
        when(foodService.update(eq(1L), any(FoodRequest.class))).thenReturn(sampleFood());

        mockMvc.perform(put("/api/v1/foods/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void delete_existingFood_returns204() throws Exception {
        mockMvc.perform(delete("/api/v1/foods/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void getAlerts_returns200WithAlertsFromGrpcFacade() throws Exception {
        when(foodService.getAlerts(false)).thenReturn(List.of(
                new AlertResponse(1L, 1L, "Lait", "Lait expire dans 2 jour(s)",
                        "2026-11-25", "2026-11-27", "PENDING", "2026-11-25T10:00:00")));

        mockMvc.perform(get("/api/v1/foods/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].foodName").value("Lait"));
    }

    @Test
    void getAdvice_whenRemoteServiceUnavailable_returns503() throws Exception {
        when(foodService.getAdvice(any()))
                .thenThrow(new RemoteServiceUnavailableException("Advice indisponible", new RuntimeException()));

        mockMvc.perform(get("/api/v1/foods/advice"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }
}
