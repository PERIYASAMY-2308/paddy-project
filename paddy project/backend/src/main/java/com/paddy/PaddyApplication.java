package com.paddy;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@SpringBootApplication
public class PaddyApplication {
    public static void main(String[] args) { SpringApplication.run(PaddyApplication.class, args); }

    @Bean
    WebMvcConfigurer cors(@Value("${app.cors-origin}") String origin) {
        return new WebMvcConfigurer() {
            @Override public void addCorsMappings(CorsRegistry r) {
                r.addMapping("/api/**").allowedOrigins(origin).allowedMethods("GET", "POST", "PUT").allowedHeaders("*");
            }
        };
    }
}
