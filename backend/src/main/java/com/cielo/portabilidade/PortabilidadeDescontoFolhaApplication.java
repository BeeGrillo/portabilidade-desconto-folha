package com.cielo.portabilidade;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PortabilidadeDescontoFolhaApplication {

    public static void main(String[] args) {
        SpringApplication.run(PortabilidadeDescontoFolhaApplication.class, args);
    }
}
