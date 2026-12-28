package io.github.sasidharprakhya.rageval;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class RagEvalApplication {

    public static void main(String[] args) {
        SpringApplication.run(RagEvalApplication.class, args);
    }
}
