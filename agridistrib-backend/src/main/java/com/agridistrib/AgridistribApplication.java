package com.agridistrib;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée de l'application AgriDistrib.
 *
 * @SpringBootApplication combine trois annotations :
 *   - @Configuration      : cette classe est source de beans Spring
 *   - @EnableAutoConfiguration : Spring Boot configure automatiquement
 *                              les beans selon les dépendances présentes
 *   - @ComponentScan      : Spring scanne le package com.agridistrib
 *                           et tous ses sous-packages pour trouver
 *                           les @Service, @Repository, @Controller...
 *
 * LANCEMENT :
 *   - En développement : mvn spring-boot:run
 *   - En production    : java -jar agridistrib-1.0.0.jar
 *   - Avec Docker      : docker-compose up
 *
 * L'application démarre sur http://localhost:8080
 * Swagger UI disponible sur : http://localhost:8080/swagger-ui.html
 */
@SpringBootApplication
public class AgridistribApplication {

	public static void main(String[] args) {
		SpringApplication.run(AgridistribApplication.class, args);
	}
}