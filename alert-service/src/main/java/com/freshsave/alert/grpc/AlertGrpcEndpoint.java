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
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;

import java.util.List;

@GrpcService
public class AlertGrpcEndpoint extends AlertGrpcServiceGrpc.AlertGrpcServiceImplBase {

    private static final Logger log = LoggerFactory.getLogger(AlertGrpcEndpoint.class);

    private final AlertDomainService domainService;

    public AlertGrpcEndpoint(AlertDomainService domainService) {
        this.domainService = domainService;
    }

    @Override
    public void createExpiryAlert(CreateExpiryAlertRequest request,
                                  StreamObserver<CreateExpiryAlertResponse> responseObserver) {
        try {
            int threshold = request.getThresholdDays() > 0 ? request.getThresholdDays() : 3;
            AlertDomainService.CreationResult result = domainService.createExpiryAlert(
                    request.getFoodId(), request.getFoodName(), request.getExpirationDate(), threshold);

            responseObserver.onNext(CreateExpiryAlertResponse.newBuilder()
                    .setAlert(toMessage(result.alert()))
                    .setDuplicatePrevented(result.duplicatePrevented())
                    .build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(toStatus(e).asRuntimeException());
        }
    }

    @Override
    public void getExpiryAlerts(GetAlertsRequest request, StreamObserver<GetAlertsResponse> responseObserver) {
        try {
            List<Alert> alerts = domainService.findAlerts(request.getOnlyPending());
            GetAlertsResponse.Builder builder = GetAlertsResponse.newBuilder();
            alerts.forEach(a -> builder.addAlerts(toMessage(a)));
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(toStatus(e).asRuntimeException());
        }
    }

    @Override
    public void streamExpiryAlerts(StreamAlertsRequest request, StreamObserver<AlertMessage> responseObserver) {
        try {
            List<Alert> alerts = domainService.findUrgentAlerts(request.getMaxDaysRemaining());
            for (Alert alert : alerts) {
                responseObserver.onNext(toMessage(alert));
            }
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(toStatus(e).asRuntimeException());
        }
    }

    private Status toStatus(Exception e) {
        if (e instanceof IllegalArgumentException) {
            return Status.INVALID_ARGUMENT.withDescription(e.getMessage());
        }
        if (e instanceof DataAccessException) {
            log.error("Base de donnees indisponible", e);
            return Status.UNAVAILABLE.withDescription("Base de donnees indisponible");
        }
        log.error("Erreur interne gRPC", e);
        return Status.INTERNAL.withDescription("Erreur interne du service d'alertes");
    }

    private AlertMessage toMessage(Alert alert) {
        return AlertMessage.newBuilder()
                .setId(alert.getId())
                .setFoodId(alert.getFoodId())
                .setFoodName(alert.getFoodName() == null ? "" : alert.getFoodName())
                .setMessage(alert.getMessage() == null ? "" : alert.getMessage())
                .setAlertDate(alert.getAlertDate() == null ? "" : alert.getAlertDate().toString())
                .setExpirationDate(alert.getExpirationDate().toString())
                .setStatus(AlertStatus.valueOf(alert.getStatus().name()))
                .setCreatedAt(alert.getCreatedAt().toString())
                .build();
    }
}
