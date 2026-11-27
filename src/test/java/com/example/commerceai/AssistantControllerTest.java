
package com.example.commerceai;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssistantControllerTest {

    @Mock
    private AssistantService service;

    @InjectMocks
    private AssistantController controller;

    @Test
    void askShouldReturnAnswerFromService() {
        // Arrange
        String question = "What is SAP Commerce Cloud?";
        String expectedAnswer = "SAP Commerce Cloud is an enterprise commerce platform.";

        when(service.ask(question)).thenReturn(expectedAnswer);

        // Act
        AssistantController.AskResponse response =
                controller.ask(new AssistantController.AskRequest(question));

        // Assert
        assertEquals(expectedAnswer, response.answer());
        verify(service).ask(question);
    }
}
