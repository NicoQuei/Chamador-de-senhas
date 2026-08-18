package br.com.chamador.config;

import br.com.chamador.domain.service.PoliticaChamada;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Publica os objetos de domínio puros como beans, sem poluí-los com anotações do Spring. */
@Configuration
public class DominioConfig {

    @Bean
    public PoliticaChamada politicaChamada(ChamadorProperties properties) {
        return new PoliticaChamada(properties.proporcaoPrioridade());
    }
}
