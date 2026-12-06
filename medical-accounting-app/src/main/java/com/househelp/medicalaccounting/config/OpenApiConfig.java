package com.househelp.medicalaccounting.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI homeMedicineCabinetOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Домашняя аптечка API")
                .version("1.0.0")
                .description("""
                        REST API для учёта лекарств в домашней аптечке.

                        Справочник лекарств хранит название, активные компоненты, дозировку,
                        лекарственную форму и упаковку. Остаток в аптечке измеряется в единице,
                        которая однозначно выводится из формы и упаковки:
                        мл для жидкостей, г для порошка в баночке и мазей, пакетики для порошка
                        в пакетиках, таблетки/капсулы/штуки для дискретных форм.
                        """));
    }
}
