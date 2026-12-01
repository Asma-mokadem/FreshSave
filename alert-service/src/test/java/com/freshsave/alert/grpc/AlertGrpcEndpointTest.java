package com.freshsave.alert.grpc;

import com.freshsave.alert.entity.Alert;
import com.freshsave.alert.grpc.v1.AlertGrpcServiceGrpc;
import com.freshsave.alert.grpc.v1.AlertMessage;
import com.freshsave.alert.grpc.v1.AlertStatus;
import com.freshsave.alert.grpc.v1.CreateExpiryAlertRequest;
import com.freshsave.alert.grpc.v1.CreateExpiryAlertResponse;
import com.freshsave.alert.grpc.v1.GetAlertsRequest;
import com.freshsave.alert.grpc.v1.GetAlertsResponse;
import com.freshsave.alert.grpc.v1.StreamAlertsRequest;
import com.freshsave.alert.service.AlertDomainService;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertGrpcEndpointTest {

    @Mock
    private AlertDomainService domainService;

    private Server server;
    private ManagedChannel channel;
    private AlertGrpcServiceGrpc.AlertGrpcServiceBlockingStub stub;

    @BeforeEach
    void startServer() throws IOException {
        // Port 0 = le systeme choisit un port libre : aucun conflit possible.
        server = ServerBuilder.forPort(0)
                .addService(new AlertGrpcEndpoint(domainService))
                .build()
                .start();
        channel = ManagedChannelBuilder.forAddress("localhost", server.getPort())
                .usePlaintext()
                .build();
        stub = AlertGrpcServiceGrpc.newBlockingStub(channel);
    }

    @AfterEach
    void stopServer() {
        channel.shutdownNow();
        server.shutdownNow();
    }

    private Alert sampleAlert(long id, String foodName) {
        Alert alert = new Alert();
        alert.setFoodId(1L);
        alert.setFoodName(foodName);
        alert.setMessage(foodName + " expire dans 2 jour(s)");
        alert.setAlertDate(LocalDate.of(2026, 11, 25));
        alert.setExpirationDate(LocalDate.of(2026, 11, 27));
        alert.setStatus(com.freshsave.alert.entity.AlertStatus.PENDING);
        ReflectionTestUtils.setField(alert, "id", id);
        ReflectionTestUtils.setField(alert, "createdAt", LocalDateTime.of(2026, 11, 25, 10, 0));
        return alert;
    }

    private CreateExpiryAlertRequest createRequest(int threshold) {
        return CreateExpiryAlertRequest.newBuilder()
                .setFoodId(1L)
                .setFoodName("Lait")
                .setExpirationDate("2026-11-27")
                .setThresholdDays(threshold)
                .build();
    }

    // ---------- CreateExpiryAlert (Unary) ----------

    @Test
    void createExpiryAlert_success_returnsPendingAlert() {
        when(domainService.createExpiryAlert(1L, "Lait", "2026-11-27", 3))
                .thenReturn(new AlertDomainService.CreationResult(sampleAlert(1L, "Lait"), false));

        CreateExpiryAlertResponse response = stub.createExpiryAlert(createRequest(3));

        assertThat(response.getDuplicatePrevented()).isFalse();
        assertThat(response.getAlert().getId()).isEqualTo(1L);
        assertThat(response.getAlert().getFoodName()).isEqualTo("Lait");
        assertThat(response.getAlert().getStatus()).isEqualTo(AlertStatus.PENDING);
        assertThat(response.getAlert().getExpirationDate()).isEqualTo("2026-11-27");
    }

    @Test
    void createExpiryAlert_duplicate_setsDuplicatePreventedAndKeepsSameId() {
        when(domainService.createExpiryAlert(1L, "Lait", "2026-11-27", 3))
                .thenReturn(new AlertDomainService.CreationResult(sampleAlert(7L, "Lait"), true));

        CreateExpiryAlertResponse response = stub.createExpiryAlert(createRequest(3));

        assertThat(response.getDuplicatePrevented()).isTrue();
        assertThat(response.getAlert().getId()).isEqualTo(7L);
    }

    @Test
    void createExpiryAlert_withoutThreshold_usesDefaultOf3() {
        when(domainService.createExpiryAlert(1L, "Lait", "2026-11-27", 3))
                .thenReturn(new AlertDomainService.CreationResult(sampleAlert(1L, "Lait"), false));

        stub.createExpiryAlert(createRequest(0));

        verify(domainService).createExpiryAlert(1L, "Lait", "2026-11-27", 3);
    }

    @Test
    void createExpiryAlert_invalidInput_returnsInvalidArgument() {
        when(domainService.createExpiryAlert(1L, "Lait", "2026-11-27", 3))
                .thenThrow(new IllegalArgumentException("food_id doit etre superieur a 0"));

        assertThatThrownBy(() -> stub.createExpiryAlert(createRequest(3)))
                .isInstanceOfSatisfying(StatusRuntimeException.class, e -> {
                    assertThat(e.getStatus().getCode()).isEqualTo(Status.Code.INVALID_ARGUMENT);
                    assertThat(e.getStatus().getDescription()).contains("food_id");
                });
    }

    @Test
    void createExpiryAlert_databaseDown_returnsUnavailable() {
        when(domainService.createExpiryAlert(1L, "Lait", "2026-11-27", 3))
                .thenThrow(new DataAccessResourceFailureException("db down"));

        assertThatThrownBy(() -> stub.createExpiryAlert(createRequest(3)))
                .isInstanceOfSatisfying(StatusRuntimeException.class,
                        e -> assertThat(e.getStatus().getCode()).isEqualTo(Status.Code.UNAVAILABLE));
    }

    @Test
    void createExpiryAlert_unexpectedError_returnsInternal() {
        when(domainService.createExpiryAlert(1L, "Lait", "2026-11-27", 3))
                .thenThrow(new IllegalStateException("boom"));

        assertThatThrownBy(() -> stub.createExpiryAlert(createRequest(3)))
                .isInstanceOfSatisfying(StatusRuntimeException.class,
                        e -> assertThat(e.getStatus().getCode()).isEqualTo(Status.Code.INTERNAL));
    }

    // ---------- GetExpiryAlerts (Unary) ----------

    @Test
    void getExpiryAlerts_onlyPending_returnsAlerts() {
        when(domainService.findAlerts(true)).thenReturn(List.of(sampleAlert(1L, "Lait")));

        GetAlertsResponse response = stub.getExpiryAlerts(
                GetAlertsRequest.newBuilder().setOnlyPending(true).build());

        assertThat(response.getAlertsList()).hasSize(1);
        assertThat(response.getAlerts(0).getFoodName()).isEqualTo("Lait");
    }

    // ---------- StreamExpiryAlerts (Server Streaming) ----------

    @Test
    void streamExpiryAlerts_sendsOneMessagePerUrgentAlert() {
        when(domainService.findUrgentAlerts(3))
                .thenReturn(List.of(sampleAlert(1L, "Lait"), sampleAlert(2L, "Yaourt")));

        Iterator<AlertMessage> stream = stub.streamExpiryAlerts(
                StreamAlertsRequest.newBuilder().setMaxDaysRemaining(3).build());
        List<String> names = new ArrayList<>();
        stream.forEachRemaining(message -> names.add(message.getFoodName()));

        assertThat(names).containsExactly("Lait", "Yaourt");
    }

    @Test
    void streamExpiryAlerts_invalidArgument_failsTheStream() {
        when(domainService.findUrgentAlerts(-1))
                .thenThrow(new IllegalArgumentException("max_days_remaining doit etre superieur ou egal a 0"));

        Iterator<AlertMessage> stream = stub.streamExpiryAlerts(
                StreamAlertsRequest.newBuilder().setMaxDaysRemaining(-1).build());

        assertThatThrownBy(stream::next)
                .isInstanceOfSatisfying(StatusRuntimeException.class,
                        e -> assertThat(e.getStatus().getCode()).isEqualTo(Status.Code.INVALID_ARGUMENT));
    }
}
