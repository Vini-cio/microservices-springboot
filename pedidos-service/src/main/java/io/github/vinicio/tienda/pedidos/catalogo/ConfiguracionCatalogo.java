package io.github.vinicio.tienda.pedidos.catalogo;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
class ConfiguracionCatalogo {

	/** Builder con balanceo de carga entre las instancias del catálogo y tiempos de espera acotados. */
	@Bean
	@LoadBalanced
	RestClient.Builder restClientBuilder() {
		HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
		JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(cliente);
		fabrica.setReadTimeout(Duration.ofSeconds(3));
		return RestClient.builder().requestFactory(fabrica);
	}

	/**
	 * Si al menos la mitad de las últimas llamadas falla, el circuito se abre durante 10 s
	 * y los pedidos responden 503 al instante en lugar de esperar al catálogo.
	 */
	@Bean
	Customizer<Resilience4JCircuitBreakerFactory> circuitoCatalogo() {
		return fabrica -> fabrica.configure(config -> config
				.circuitBreakerConfig(CircuitBreakerConfig.custom()
						.slidingWindowSize(10)
						.minimumNumberOfCalls(4)
						.failureRateThreshold(50)
						.waitDurationInOpenState(Duration.ofSeconds(10))
						.permittedNumberOfCallsInHalfOpenState(2)
						.ignoreExceptions(ErrorDeNegocio.class)
						.build())
				.timeLimiterConfig(TimeLimiterConfig.custom().timeoutDuration(Duration.ofSeconds(4)).build()),
				"catalogo");
	}
}
