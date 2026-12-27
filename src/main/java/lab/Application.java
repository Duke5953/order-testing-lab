package lab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class Application {
    public static void main(String[] args) { SpringApplication.run(Application.class, args); }
    @Bean CommandLineRunner seed(Products products) {
        return args -> products.save(new Product("Notebook", new java.math.BigDecimal("19.90"), 10));
    }
}
