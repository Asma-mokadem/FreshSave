package com.freshsave.food.client;

import com.freshsave.food.dto.AdviceResponse;
import com.freshsave.food.exception.RemoteServiceUnavailableException;
import com.freshsave.food.ws.AdviceItem;
import com.freshsave.food.ws.GetAdviceByFoodTypeRequest;
import com.freshsave.food.ws.GetAdviceByFoodTypeResponse;
import com.freshsave.food.ws.GetAllAdviceRequest;
import com.freshsave.food.ws.GetAllAdviceResponse;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.ws.client.WebServiceClientException;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.SoapFaultClientException;

import java.util.List;

@Component
public class AdviceSoapClient {

    private static final Logger log = LoggerFactory.getLogger(AdviceSoapClient.class);

    private final WebServiceTemplate template;

    public AdviceSoapClient(WebServiceTemplate adviceWebServiceTemplate) {
        this.template = adviceWebServiceTemplate;
    }

    @Retry(name = "adviceService", fallbackMethod = "byCategoryFallback")
    @CircuitBreaker(name = "adviceService")
    public List<AdviceResponse> getAdviceByCategory(String category) {
        GetAdviceByFoodTypeRequest request = new GetAdviceByFoodTypeRequest();
        request.setFoodCategory(category);
        try {
            GetAdviceByFoodTypeResponse response =
                    (GetAdviceByFoodTypeResponse) template.marshalSendAndReceive(request);
            return toResponses(response.getAdviceList());
        } catch (SoapFaultClientException e) {
            throw new IllegalArgumentException("Advice Service a refuse la categorie : " + e.getFaultStringOrReason());
        } catch (WebServiceClientException e) {
            throw new RemoteServiceUnavailableException("Advice Service injoignable", e);
        }
    }

    public List<AdviceResponse> byCategoryFallback(String category, RemoteServiceUnavailableException e) {
        log.warn("Advice Service indisponible : conseil generique renvoye ({})", e.getMessage());
        return List.of(defaultAdvice(category));
    }

    public List<AdviceResponse> byCategoryFallback(String category, CallNotPermittedException e) {
        log.warn("Circuit Breaker ouvert pour Advice Service : conseil generique renvoye");
        return List.of(defaultAdvice(category));
    }

    @Retry(name = "adviceService", fallbackMethod = "allFallback")
    @CircuitBreaker(name = "adviceService")
    public List<AdviceResponse> getAllAdvice() {
        try {
            GetAllAdviceResponse response =
                    (GetAllAdviceResponse) template.marshalSendAndReceive(new GetAllAdviceRequest());
            return toResponses(response.getAdviceList());
        } catch (SoapFaultClientException e) {
            throw new IllegalArgumentException("Advice Service a refuse la requete : " + e.getFaultStringOrReason());
        } catch (WebServiceClientException e) {
            throw new RemoteServiceUnavailableException("Advice Service injoignable", e);
        }
    }

    public List<AdviceResponse> allFallback(RemoteServiceUnavailableException e) {
        log.warn("Advice Service indisponible : conseil generique renvoye ({})", e.getMessage());
        return List.of(defaultAdvice("OTHER"));
    }

    public List<AdviceResponse> allFallback(CallNotPermittedException e) {
        log.warn("Circuit Breaker ouvert pour Advice Service : conseil generique renvoye");
        return List.of(defaultAdvice("OTHER"));
    }

    private AdviceResponse defaultAdvice(String category) {
        return new AdviceResponse(0L, category, "Conseil general",
                "Conserver au frais entre 2 et 4 degres C.");
    }

    private List<AdviceResponse> toResponses(List<AdviceItem> items) {
        return items.stream()
                .map(i -> new AdviceResponse(i.getId(), i.getFoodCategory(), i.getTitle(), i.getDescription()))
                .toList();
    }
}
