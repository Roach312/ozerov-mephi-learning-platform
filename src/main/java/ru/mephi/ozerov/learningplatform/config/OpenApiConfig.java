package ru.mephi.ozerov.learningplatform.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI learningPlatformOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Learning Platform API")
                        .version("1.0.0")
                        .description("""
                                Учебная платформа: курсы, модули, уроки, задания, тесты, записи студентов и аналитика.
                                Сначала получите JWT через POST /api/auth/login и передавайте его как Authorization: Bearer.
                                Роли: STUDENT, TEACHER, ADMIN."""))
                .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("JWT из POST /api/auth/login или /api/auth/register")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
