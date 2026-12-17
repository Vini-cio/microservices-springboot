package io.github.vinicio.tienda.catalogo.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Añade la cabecera {@code X-Atendido-Por} con la instancia que respondió. Con varias
 * instancias del catálogo se ve cómo el gateway reparte las peticiones entre ellas.
 */
@Component
public class InstanciaFilter extends OncePerRequestFilter {

	private final String instancia;

	public InstanciaFilter(@Value("${eureka.instance.instance-id:${spring.application.name}}") String instancia) {
		this.instancia = instancia;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		response.setHeader("X-Atendido-Por", instancia);
		chain.doFilter(request, response);
	}
}
