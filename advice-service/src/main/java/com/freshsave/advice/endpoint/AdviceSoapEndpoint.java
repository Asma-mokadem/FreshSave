package com.freshsave.advice.endpoint;

import com.freshsave.advice.config.WebServiceConfig;
import com.freshsave.advice.entity.Advice;
import com.freshsave.advice.service.AdviceService;
import com.freshsave.advice.ws.AdviceItem;
import com.freshsave.advice.ws.GetAdviceByFoodTypeRequest;
import com.freshsave.advice.ws.GetAdviceByFoodTypeResponse;
import com.freshsave.advice.ws.GetAllAdviceRequest;
import com.freshsave.advice.ws.GetAllAdviceResponse;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@Endpoint
public class AdviceSoapEndpoint {

    private final AdviceService adviceService;

    public AdviceSoapEndpoint(AdviceService adviceService) {
        this.adviceService = adviceService;
    }

    @PayloadRoot(namespace = WebServiceConfig.NAMESPACE, localPart = "GetAdviceByFoodTypeRequest")
    @ResponsePayload
    public GetAdviceByFoodTypeResponse getAdviceByFoodType(@RequestPayload GetAdviceByFoodTypeRequest request) {
        GetAdviceByFoodTypeResponse response = new GetAdviceByFoodTypeResponse();
        for (Advice advice : adviceService.findByCategory(request.getFoodCategory())) {
            response.getAdviceList().add(toItem(advice));
        }
        return response;
    }

    @PayloadRoot(namespace = WebServiceConfig.NAMESPACE, localPart = "GetAllAdviceRequest")
    @ResponsePayload
    public GetAllAdviceResponse getAllAdvice(@RequestPayload GetAllAdviceRequest request) {
        GetAllAdviceResponse response = new GetAllAdviceResponse();
        for (Advice advice : adviceService.findAll()) {
            response.getAdviceList().add(toItem(advice));
        }
        return response;
    }

    private AdviceItem toItem(Advice advice) {
        AdviceItem item = new AdviceItem();
        item.setId(advice.getId());
        item.setFoodCategory(advice.getFoodCategory());
        item.setTitle(advice.getTitle());
        item.setDescription(advice.getDescription());
        return item;
    }
}
