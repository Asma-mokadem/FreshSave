package com.freshsave.advice.exception;

import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;

@SoapFault(faultCode = FaultCode.CLIENT, faultStringOrReason = "Categorie alimentaire invalide")
public class InvalidCategorySoapException extends RuntimeException {

    public InvalidCategorySoapException(String message) {
        super(message);
    }
}
