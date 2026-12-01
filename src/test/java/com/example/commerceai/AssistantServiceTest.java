
package com.example.commerceai;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class AssistantServiceTest {

    private AssistantService service;
    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();

        mockServer = MockRestServiceServer.bindTo(builder).build();

        service = new AssistantService(
                builder.build(),
                new ObjectMapper(),
                "test-model"
        );
    }

    @Test
    void askShouldReturnGeneratedAnswer() {

        mockServer.expect(requestTo("/v1/responses"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andRespond(withSuccess("""
                    {
                      "output_text": "SAP Commerce is an enterprise commerce platform."
                    }
                    """, MediaType.APPLICATION_JSON));

        String result = service.ask("What is SAP Commerce?");

        assertEquals(
                "SAP Commerce is an enterprise commerce platform.",
                result
        );

        mockServer.verify();
    }

    @Test
    void intentShouldMapProductSearchResponse() {

        mockServer.expect(requestTo("/v1/responses"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andRespond(withSuccess("""
                    {
                      "output_text": "{\\"intent\\":\\"product_search\\",\\"category\\":\\"laptops\\",\\"budget\\":1500,\\"budgetOperator\\":\\"LESS_THAN\\",\\"mustHave\\":[\\"16GB RAM\\"],\\"clarifyingQuestion\\":null}"
                    }
                    """, MediaType.APPLICATION_JSON));

        ProductIntent result = service.intent(
                "Find me a laptop under CAD 1500 with 16GB RAM"
        );

        assertEquals("product_search", result.intent());
        assertEquals("laptops", result.category());
        assertEquals(
                new java.math.BigDecimal("1500"),
                result.budget()
        );
        assertEquals("LESS_THAN", result.budgetOperator());
        assertTrue(result.mustHave().contains("16GB RAM"));
        assertNull(result.clarifyingQuestion());

        mockServer.verify();
    }

    @Test
    void intentShouldMapProductComparisonResponse() {
        // Mock product_comparison JSON response
        mockServer.expect(requestTo("/v1/responses"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andRespond(withSuccess("""
                    {
                       "output_text": "{\\"intent\\":\\"product_comparison\\",\\"category\\":\\"laptops\\",\\"budget\\":2000,\\"budgetOperator\\":\\"LESS_THAN\\",\\"mustHave\\":[\\"32GB RAM\\"],\\"clarifyingQuestion\\":null}"
                    }
                    """, MediaType.APPLICATION_JSON));

        // Call service.intent()
        ProductIntent result = service.intent(
                "What is the difference between a laptop and a desktop computer?"
        );

        // Assert intent, category, budget,
        // budgetOperator and mustHave
        assertEquals("product_comparison", result.intent());
        assertEquals("laptops", result.category());
        assertEquals(
                new java.math.BigDecimal("2000"),
                result.budget()
        );
        assertEquals("LESS_THAN", result.budgetOperator());
        assertTrue(result.mustHave().contains("32GB RAM"));
        assertNull(result.clarifyingQuestion());

        mockServer.verify();
    }

    @Test
    void commerceShouldExecuteProductSearchAndReturnFinalAnswer() {

        mockServer.expect(requestTo("/v1/responses"))
                .andRespond(withSuccess("""
                {
                  "id": "response-1",
                  "output": [
                    {
                      "type": "function_call",
                      "name": "search_products",
                      "call_id": "call-123",
                      "arguments": "{\\"query\\":\\"laptop\\"}"
                    }
                  ]
                }
                """, MediaType.APPLICATION_JSON));

        mockServer.expect(requestTo("/v1/responses"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("call-123")))
                .andRespond(withSuccess("""
                {
                  "output_text": "I found two laptops: Latitude Pro 14 and Latitude Work 15."
                }
                """, MediaType.APPLICATION_JSON));

        String result = service.commerce("Find me a laptop");

        assertTrue(result.contains("Latitude Pro 14"));
        assertTrue(result.contains("Latitude Work 15"));

        mockServer.verify();
    }


    @Test
    void commerceShouldRejectUnknownTool() {

        mockServer.expect(requestTo("/v1/responses"))
                .andRespond(withSuccess("""
                {
                  "output": [
                    {
                      "type": "function_call",
                      "name": "delete_all_products",
                      "call_id": "call-456",
                      "arguments": "{}"
                    }
                  ]
                }
                """, MediaType.APPLICATION_JSON));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.commerce("Delete all products")
        );

        mockServer.verify();
    }


    @Test
    void commerceShouldRejectInvalidToolArguments() {

        mockServer.expect(requestTo("/v1/responses"))
                .andRespond(withSuccess("""
                {
                  "output": [
                    {
                      "type": "function_call",
                      "name": "search_products",
                      "call_id": "call-789",
                      "arguments": "{\\"query\\":\\"\\"}"
                    }
                  ]
                }
                """, MediaType.APPLICATION_JSON));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.commerce("Find products")
        );

        mockServer.verify();
    }

}
