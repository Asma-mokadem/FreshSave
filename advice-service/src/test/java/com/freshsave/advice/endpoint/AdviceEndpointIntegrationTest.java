package com.freshsave.advice.endpoint;

import com.freshsave.advice.entity.Advice;
import com.freshsave.advice.repository.AdviceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ws.test.server.MockWebServiceClient;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.transform.StringSource;

import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.ws.test.server.RequestCreators.withPayload;
import static org.springframework.ws.test.server.ResponseMatchers.clientOrSenderFault;
import static org.springframework.ws.test.server.ResponseMatchers.xpath;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration",
        "spring.sql.init.mode=never",
        "spring.datasource.password=test"
})
class AdviceEndpointIntegrationTest {

    private static final String NS = "http://freshsave.com/advice/ws";
    private static final Map<String, String> NAMESPACES = Map.of("ws", NS);

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    @Qualifier("advice")
    private DefaultWsdl11Definition wsdl;

    @MockBean
    private AdviceRepository adviceRepository;

    private MockWebServiceClient client;

    @BeforeEach
    void setUp() {
        client = MockWebServiceClient.createClient(applicationContext);
    }

    private Advice advice(long id, String category, String title) {
        Advice advice = new Advice();
        advice.setFoodCategory(category);
        advice.setTitle(title);
        advice.setDescription("Description " + title);
        ReflectionTestUtils.setField(advice, "id", id);
        return advice;
    }

    private StringSource byCategoryRequest(String category) {
        return new StringSource(
                "<ws:GetAdviceByFoodTypeRequest xmlns:ws=\"" + NS + "\">"
                        + "<ws:foodCategory>" + category + "</ws:foodCategory>"
                        + "</ws:GetAdviceByFoodTypeRequest>");
    }

    // ---------- GetAdviceByFoodType ----------

    @Test
    void getAdviceByFoodType_dairy_returnsOneAdviceItem() throws Exception {
        when(adviceRepository.findByFoodCategoryOrderByIdAsc("DAIRY"))
                .thenReturn(List.of(advice(1L, "DAIRY", "Produits laitiers au frais")));

        client.sendRequest(withPayload(byCategoryRequest("DAIRY")))
                .andExpect(xpath("count(/ws:GetAdviceByFoodTypeResponse/ws:adviceList)", NAMESPACES)
                        .evaluatesTo(1))
                .andExpect(xpath("/ws:GetAdviceByFoodTypeResponse/ws:adviceList/ws:title", NAMESPACES)
                        .evaluatesTo("Produits laitiers au frais"))
                .andExpect(xpath("/ws:GetAdviceByFoodTypeResponse/ws:adviceList/ws:foodCategory", NAMESPACES)
                        .evaluatesTo("DAIRY"));
    }

    @Test
    void getAdviceByFoodType_lowerCaseCategory_isNormalized() throws Exception {
        when(adviceRepository.findByFoodCategoryOrderByIdAsc("DAIRY"))
                .thenReturn(List.of(advice(1L, "DAIRY", "Produits laitiers au frais")));

        client.sendRequest(withPayload(byCategoryRequest("dairy")))
                .andExpect(xpath("count(//ws:adviceList)", NAMESPACES).evaluatesTo(1));
    }

    @Test
    void getAdviceByFoodType_categoryWithoutAdvice_returnsEmptyList() throws Exception {
        when(adviceRepository.findByFoodCategoryOrderByIdAsc("BEVERAGES")).thenReturn(List.of());

        client.sendRequest(withPayload(byCategoryRequest("BEVERAGES")))
                .andExpect(xpath("count(//ws:adviceList)", NAMESPACES).evaluatesTo(0))
                .andExpect(xpath("/ws:GetAdviceByFoodTypeResponse", NAMESPACES).exists());
    }

    // ---------- GetAllAdvice ----------

    @Test
    void getAllAdvice_returnsEveryAdviceItem() throws Exception {
        when(adviceRepository.findAllByOrderByIdAsc()).thenReturn(List.of(
                advice(1L, "DAIRY", "Produits laitiers au frais"),
                advice(2L, "MEAT_FISH", "Viandes et poissons crus")));

        StringSource request = new StringSource("<ws:GetAllAdviceRequest xmlns:ws=\"" + NS + "\"/>");

        client.sendRequest(withPayload(request))
                .andExpect(xpath("count(/ws:GetAllAdviceResponse/ws:adviceList)", NAMESPACES).evaluatesTo(2))
                .andExpect(xpath("/ws:GetAllAdviceResponse/ws:adviceList[2]/ws:foodCategory", NAMESPACES)
                        .evaluatesTo("MEAT_FISH"));
    }

    // ---------- SOAP Fault ----------

    @Test
    void getAdviceByFoodType_emptyCategory_returnsClientSoapFault() throws Exception {
        client.sendRequest(withPayload(byCategoryRequest("")))
                .andExpect(clientOrSenderFault("Categorie alimentaire invalide"));
    }

    @Test
    void getAdviceByFoodType_unknownCategory_returnsClientSoapFault() throws Exception {
        client.sendRequest(withPayload(byCategoryRequest("PIZZA")))
                .andExpect(clientOrSenderFault("Categorie alimentaire invalide"));
    }

    // ---------- Contrat WSDL ----------

    @Test
    void wsdl_exposesBothOperationsAndTargetNamespace() throws Exception {
        StringWriter writer = new StringWriter();
        TransformerFactory.newInstance().newTransformer()
                .transform(wsdl.getSource(), new StreamResult(writer));
        String content = writer.toString();

        assertThat(content)
                .contains(NS)
                .contains("GetAdviceByFoodType")
                .contains("GetAllAdvice")
                .contains("AdvicePort");
    }
}
