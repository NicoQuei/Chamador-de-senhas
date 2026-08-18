package br.com.chamador.infrastructure.seed;

import br.com.chamador.config.ChamadorProperties;
import br.com.chamador.domain.model.Guiche;
import br.com.chamador.domain.repository.GuicheRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Cria os guichês configurados na primeira execução, para o sistema já subir usável. */
@Component
public class CargaInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    private final GuicheRepository guicheRepository;
    private final ChamadorProperties properties;

    public CargaInicial(GuicheRepository guicheRepository, ChamadorProperties properties) {
        this.guicheRepository = guicheRepository;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        properties.guichesIniciais().stream()
                .map(String::trim)
                .filter(nome -> !nome.isEmpty())
                .filter(nome -> !guicheRepository.existsByNomeIgnoreCase(nome))
                .forEach(nome -> {
                    guicheRepository.save(new Guiche(nome, null));
                    log.info("Guichê \"{}\" criado", nome);
                });
    }
}
