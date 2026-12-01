package com.freshsave.gateway;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class GatewayRoutingTest {

    private static final String HEADER = "X-Gateway-Source";
    private static final String HEADER_VALUE = "FreshSave-Gateway";

    /** Faux Food Service : port libre choisi par le systeme. */
    private static final HttpServer FOOD_STUB;

    static {
        try {
            FOOD_STUB = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
        FOOD_STUB.createContext("/", GatewayRoutingTest::handle);
        FOOD_STUB.start();
    }

    @AfterAll
    static void stopStub() {
        FOOD_STUB.stop(0);
    }

    @DynamicPropertySource
    static void routeToStub(DynamicPropertyRegistry registry) {
        registry.add("FOOD_SERVICE_URI", () -> "http://127.0.0.1:" + FOOD_STUB.getAddress().getPort());
    }

    private static void handle(HttpExchange exchange) throws IOException {
        exchange.getRequestBody().readAllBytes();
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        int status = 404;
        String body = "{\"status\":404}";
        if ("GET".equals(method) && "/api/v1/foods".equals(path)) {
            status = 200;
            body = "[]";
        } else if ("POST".equals(method) && "/api/v1/foods".equals(path)) {
            status = 201;
            body = "{\"stub\":\"created\"}";
        }

        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void get_foods_isRoutedAndGetsGatewayHeader() {
        webTestClient.get().uri("/api/v1/foods")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HEADER, HEADER_VALUE)
                .expectBody().json("[]");
    }

    @Test
    void post_foods_isForwardedAndKeeps201() {
        webTestClient.post().uri("/api/v1/foods")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Lait\"}")
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().valueEquals(HEADER, HEADER_VALUE)
                .expectBody().jsonPath("$.stub").isEqualTo("created");
    }

    @Test
    void businessError_fromFoodService_isRelayedUnchanged() {
        webTestClient.get().uri("/api/v1/foods/999")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.status").isEqualTo(404);
    }

    @Test
    void unknownRoute_returns404() {
        webTestClient.get().uri("/autre")
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void otherApiVersion_isNotRouted() {
        webTestClient.get().uri("/api/v2/foods")
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void actuatorHealth_isUp() {
        webTestClient.get().uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP");
    }
}
