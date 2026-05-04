package br.com.agrosense.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class SwaggerConfig {

        @Bean
        public OpenAPI openAPI() {
                SecurityScheme jwtScheme = new SecurityScheme().type(SecurityScheme.Type.HTTP)
                                .scheme("bearer").bearerFormat("JWT").name("JWT");

                SecurityScheme apiTokenScheme =
                                new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                                                .in(SecurityScheme.In.HEADER).name("X-Agro-Token");

                return new OpenAPI().info(new Info().title("AgroSense API").description(
                                "IoT agricultural platform — ESP32 devices + React web app")
                                .version("1.0.0"))
                                .addSecurityItem(new SecurityRequirement().addList("JWT"))
                                .addSecurityItem(new SecurityRequirement().addList("X-Agro-Token"))
                                .components(new Components().addSecuritySchemes("JWT", jwtScheme)
                                                .addSecuritySchemes("X-Agro-Token",
                                                                apiTokenScheme));
        }
}
