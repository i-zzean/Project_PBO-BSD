
package com.example.lemarikita.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class BiteshipConfig {

    @Bean
    public RestClient biteshipRestClient() {
        return RestClient.create("https://api.biteship.com");
    }
}
