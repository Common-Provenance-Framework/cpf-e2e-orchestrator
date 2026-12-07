package org.commonprovenanceframework.e2e.ingestion.client;

import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import tools.jackson.databind.ObjectMapper;

public class OrgSimClientConfiguration {

    @Bean
    public ErrorDecoder orgSimErrorDecoder(ObjectMapper objectMapper) {
        return new OrgSimErrorDecoder(objectMapper);
    }
}
