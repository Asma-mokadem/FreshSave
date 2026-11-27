package com.freshsave.food.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.transport.http.HttpUrlConnectionMessageSender;

import java.time.Duration;

@Configuration
public class SoapClientConfig {

    @Bean
    public Jaxb2Marshaller adviceMarshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setContextPath("com.freshsave.food.ws");
        return marshaller;
    }

    @Bean
    public WebServiceTemplate adviceWebServiceTemplate(
            Jaxb2Marshaller adviceMarshaller,
            @Value("${freshsave.advice.soap-url}") String soapUrl,
            @Value("${freshsave.advice.timeout-ms:2000}") long timeoutMs) {

        HttpUrlConnectionMessageSender sender = new HttpUrlConnectionMessageSender();
        sender.setConnectionTimeout(Duration.ofMillis(timeoutMs));
        sender.setReadTimeout(Duration.ofMillis(timeoutMs));

        WebServiceTemplate template = new WebServiceTemplate();
        template.setMarshaller(adviceMarshaller);
        template.setUnmarshaller(adviceMarshaller);
        template.setDefaultUri(soapUrl);
        template.setMessageSender(sender);
        return template;
    }
}
