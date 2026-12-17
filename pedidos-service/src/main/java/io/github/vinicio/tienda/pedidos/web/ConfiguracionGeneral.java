package io.github.vinicio.tienda.pedidos.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class ConfiguracionGeneral {

	/** Reloj inyectable: en los tests se sustituye por uno fijo. */
	@Bean
	Clock reloj() {
		return Clock.systemUTC();
	}
}
