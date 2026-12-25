package com.bookshelf.bookshelfapi.config;

import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    // Documents the two ways to choose the response language on every /api operation
    @Bean
    public GlobalOpenApiCustomizer languageParameters() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }
            openApi.getPaths().forEach((path, item) -> {
                if (!path.startsWith("/api")) {
                    return;
                }
                item.readOperations().forEach(operation -> {
                    Schema<String> langSchema = new Schema<>();
                    langSchema.setType("string");
                    langSchema.setEnum(List.of("ka", "en"));
                    langSchema.setExample("ka");
                    operation.addParametersItem(new Parameter()
                            .in("query")
                            .name("lang")
                            .required(false)
                            .description("Response language. ka (Georgian, default) or en (English). "
                                    + "Takes priority over Accept-Language. Unsupported values fall back to Georgian.")
                            .schema(langSchema));

                    Schema<String> headerSchema = new Schema<>();
                    headerSchema.setType("string");
                    headerSchema.setExample("en");
                    operation.addParametersItem(new Parameter()
                            .in("header")
                            .name("Accept-Language")
                            .required(false)
                            .description("Preferred response language when ?lang= is not given, e.g. ka or en. "
                                    + "If neither is given, Georgian is used. The chosen language is returned in Content-Language.")
                            .schema(headerSchema));
                });
            });
        };
    }
}
