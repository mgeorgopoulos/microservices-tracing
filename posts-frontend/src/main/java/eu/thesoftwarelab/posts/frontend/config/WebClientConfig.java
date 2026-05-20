package eu.thesoftwarelab.posts.frontend.config;

import eu.thesoftwarelab.posts.frontend.filter.CorrelationIdWebClientFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${webclient.base-url:http://localhost:8081}")
    private String baseUrl;

    @Bean
    public WebClient webClient(WebClient.Builder builder) {
        return builder
                .baseUrl(baseUrl)
                .filter(new CorrelationIdWebClientFilter())
                .build();
    }
}

