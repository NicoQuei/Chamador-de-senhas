package br.com.chamador.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Habilita o heartbeat das conexões SSE. */
@Configuration
@EnableScheduling
public class AgendamentoConfig {
}
