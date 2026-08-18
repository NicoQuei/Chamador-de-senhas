package br.com.chamador.domain.repository;

import br.com.chamador.domain.model.Guiche;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GuicheRepository extends JpaRepository<Guiche, Long> {

    List<Guiche> findAllByOrderByNomeAsc();

    List<Guiche> findByAtivoTrueOrderByNomeAsc();

    Optional<Guiche> findByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCase(String nome);
}
