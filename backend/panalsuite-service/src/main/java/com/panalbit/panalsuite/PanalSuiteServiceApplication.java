package com.panalbit.panalsuite;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservicio de PanalSuite: expone la API REST y persiste los datos en MySQL.
 */
@SpringBootApplication
public class PanalSuiteServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PanalSuiteServiceApplication.class, args);
    }
}
