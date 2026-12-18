package es.deusto.sd.ecoembes.client.proxies;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public final class ClientConfiguration {
    private ClientConfiguration() { }
    
    @Bean
    RestClient restClient(RestClient.Builder builder) {
        return builder.build();
    }

    
}
