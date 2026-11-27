package com.freshsave.food.client;

import com.freshsave.alert.grpc.v1.AlertGrpcServiceGrpc;
import com.freshsave.alert.grpc.v1.AlertMessage;
import com.freshsave.alert.grpc.v1.CreateExpiryAlertRequest;
import com.freshsave.alert.grpc.v1.CreateExpiryAlertResponse;
import com.freshsave.alert.grpc.v1.GetAlertsRequest;
import com.freshsave.alert.grpc.v1.GetAlertsResponse;
import com.freshsave.food.dto.AlertResponse;
import com.freshsave.food.exception.RemoteServiceUnavailableException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class AlertGrpcClient {

    private static final Logger log = LoggerFactory.getLogger(AlertGrpcClient.class);

    @GrpcClient("alert-service")
    private AlertGrpcServiceGrpc.AlertGrpcServiceBlockingStub stub;

    private final long deadlineMs;
    private final int thresholdDays;

    public AlertGrpcClient(@Value("${freshsave.alert.deadline-ms:2000}") long deadlineMs,
                           @Value("${freshsave.alert.threshold-days:3}") int thresholdDays) {
        this.deadlineMs = deadlineMs;
        this.thresholdDays = thresholdDays;
    }

    @Retry(name = "alertService", fallbackMethod = "createFallback")
    @CircuitBreaker(name = "alertService")
    public AlertOutcome createExpiryAlert(Long foodId, String foodName, LocalDate expirationDate) {
        CreateExpiryAlertRequest request = CreateExpiryAlertRequest.newBuilder()
                .setFoodId(foodId)
                .setFoodName(foodName)
                .setExpirationDate(expirationDate.toString())
                .setThresholdDays(thresholdDays)
                .build();
        try {
            CreateExpiryAlertResponse response = stub().createExpiryAlert(request);
            String status = response.getDuplicatePrevented()
                    ? AlertOutcome.DUPLICATE_PREVENTED : AlertOutcome.CREATED;
            return new AlertOutcome(status, toResponse(response.getAlert()));
        } catch (StatusRuntimeException e) {
            throw translate(e);
        }
    }

    public AlertOutcome createFallback(Long foodId, String foodName, LocalDate expirationDate,
                                       RemoteServiceUnavailableException e) {
        log.warn("Alert Service indisponible pour l'aliment {} : alerte reportee ({})", foodId, e.getMessage());
        return new AlertOutcome(AlertOutcome.RETRY_SCHEDULED, null);
    }

    public AlertOutcome createFallback(Long foodId, String foodName, LocalDate expirationDate,
                                       CallNotPermittedException e) {
        log.warn("Circuit Breaker ouvert pour Alert Service : alerte reportee pour l'aliment {}", foodId);
        return new AlertOutcome(AlertOutcome.RETRY_SCHEDULED, null);
    }

    @CircuitBreaker(name = "alertService")
    public List<AlertResponse> getAlerts(boolean onlyPending) {
        try {
            GetAlertsResponse response = stub().getExpiryAlerts(
                    GetAlertsRequest.newBuilder().setOnlyPending(onlyPending).build());
            return response.getAlertsList().stream().map(this::toResponse).toList();
        } catch (StatusRuntimeException e) {
            throw translate(e);
        }
    }

    private AlertGrpcServiceGrpc.AlertGrpcServiceBlockingStub stub() {
        return stub.withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS);
    }

    private RuntimeException translate(StatusRuntimeException e) {
        Status.Code code = e.getStatus().getCode();
        if (code == Status.Code.UNAVAILABLE || code == Status.Code.DEADLINE_EXCEEDED) {
            return new RemoteServiceUnavailableException("Alert Service indisponible (" + code + ")", e);
        }
        return new IllegalStateException(
                "Alert Service a refuse la requete : " + code + " " + e.getStatus().getDescription(), e);
    }

    private AlertResponse toResponse(AlertMessage m) {
        return new AlertResponse(m.getId(), m.getFoodId(), m.getFoodName(), m.getMessage(),
                m.getAlertDate(), m.getExpirationDate(), m.getStatus().name(), m.getCreatedAt());
    }
}
