package com.cre.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI clinicalRuleEngineOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Clinical Rule Engine (CRE) API")
                        .description("""
                                Metadata-driven Clinical Rule Engine demonstrating:
                                - Dynamic rule building with AND/OR logic
                                - Event-driven architecture with Apache Kafka
                                - Strategy Pattern for operator evaluation
                                - Full audit trail for every processed event
                                
                                Submit a patient event → Kafka publishes it → Rule Engine evaluates →
                                Matching actions are fired → Audit log is saved.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("CRE Project")
                                .email("dev@cre.example.com"))
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/licenses/MIT")));
    }
}
