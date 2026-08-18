package br.com.chamador;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ChamadorCentralApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChamadorCentralApplication.class, args);
    }
}
