package com.example.commerceai;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
@Configuration
class OpenAiConfig {
  @Bean RestClient openAiRestClient(RestClient.Builder builder,
      @Value("${app.openai.base-url}") String baseUrl,
      @Value("${app.openai.api-key:}") String apiKey) {
    if (apiKey == null || apiKey.isBlank()) throw new IllegalStateException("Set OPENAI_API_KEY.");
    return builder.baseUrl(baseUrl)
      .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
      .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE).build();
  }
}
