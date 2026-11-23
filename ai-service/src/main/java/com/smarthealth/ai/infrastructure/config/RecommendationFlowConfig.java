package com.smarthealth.ai.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smarthealth.ai.application.port.RankingGateway;
import com.smarthealth.ai.application.port.ResponseComposer;
import com.smarthealth.ai.application.port.UserProfileGateway;
import com.smarthealth.ai.application.usecase.ExtractIntentUseCase;
import com.smarthealth.ai.application.usecase.RecommendUseCase;
import com.smarthealth.ai.infrastructure.ai.LlmResponseComposer;
import com.smarthealth.ai.infrastructure.ai.ResponseSynthesisAssistant;
import com.smarthealth.ai.infrastructure.ai.TemplateResponseComposer;
import com.smarthealth.ai.infrastructure.client.RecommendationServiceClient;
import com.smarthealth.ai.infrastructure.client.ResilientRankingGateway;
import com.smarthealth.ai.infrastructure.client.UserServiceClient;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
@EnableConfigurationProperties(DownstreamServicesProperties.class)
public class RecommendationFlowConfig {

    @Bean
    public RankingGateway rankingGateway(RestClient.Builder builder, DownstreamServicesProperties services,
                                         CircuitBreakerRegistry circuitBreakers) {
        RankingGateway client = new RecommendationServiceClient(builder.clone()
                .baseUrl(services.recommendationService().url())
                .requestFactory(requestFactory(services.recommendationService()))
                .build());
        return new ResilientRankingGateway(client, circuitBreakers.circuitBreaker("recommendationService"));
    }

    /** LLM redige a resposta quando configurado; o template determinístico é sempre o fallback. */
    @Bean
    public ResponseComposer responseComposer(ObjectProvider<ChatModel> chatModel, ObjectMapper objectMapper,
                                             MeterRegistry meterRegistry) {
        TemplateResponseComposer template = new TemplateResponseComposer();
        ChatModel model = chatModel.getIfAvailable();
        if (model == null) {
            return template;
        }
        ResponseSynthesisAssistant assistant = AiServices.builder(ResponseSynthesisAssistant.class)
                .chatModel(model)
                .build();
        return new LlmResponseComposer(assistant, template, objectMapper, meterRegistry);
    }

    /** Executor de virtual threads para tarefas de melhor esforço (registro de histórico). */
    @Bean(destroyMethod = "close")
    public ExecutorService backgroundExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    @Bean
    public UserProfileGateway userProfileGateway(RestClient.Builder builder, DownstreamServicesProperties services,
                                                 ExecutorService backgroundExecutor) {
        return new UserServiceClient(builder.clone()
                .baseUrl(services.userService().url())
                .requestFactory(requestFactory(services.userService()))
                .build(), backgroundExecutor);
    }

    @Bean
    public RecommendUseCase recommendUseCase(ExtractIntentUseCase extractIntentUseCase, RankingGateway rankingGateway,
                                             ResponseComposer responseComposer, UserProfileGateway userProfileGateway) {
        return new RecommendUseCase(extractIntentUseCase, rankingGateway, responseComposer, userProfileGateway);
    }

    static JdkClientHttpRequestFactory requestFactory(DownstreamServicesProperties.Endpoint endpoint) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(endpoint.connectTimeout()).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(endpoint.readTimeout());
        return factory;
    }
}
