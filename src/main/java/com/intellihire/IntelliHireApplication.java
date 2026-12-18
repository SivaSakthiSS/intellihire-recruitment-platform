package com.intellihire;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class IntelliHireApplication {

    public static void main(String[] args) {
        SpringApplication.run(IntelliHireApplication.class, args);
    }
}
