package com.personalfinancemanagement.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.FixedLocaleResolver;

import java.time.Clock;
import java.time.ZoneId;
import java.util.Locale;

@Configuration
public class WebConfiguration {
    @Bean
    LocaleResolver localeResolver() {
        return new FixedLocaleResolver(Locale.forLanguageTag("es-ES"));
    }

    @Bean
    Clock applicationClock() {
        return Clock.system(ZoneId.of("Europe/Madrid"));
    }
}
