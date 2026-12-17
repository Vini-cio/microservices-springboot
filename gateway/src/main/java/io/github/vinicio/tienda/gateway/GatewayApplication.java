package io.github.vinicio.tienda.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Puerta de entrada única: recibe todas las peticiones en el puerto 8080 y las
 * reparte entre las instancias registradas en Eureka.
 */
@SpringBootApplication
public class GatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(GatewayApplication.class, args);
	}
}
