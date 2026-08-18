package br.com.chamador.domain.repository;

import br.com.chamador.domain.model.ContadorSenha;
import br.com.chamador.domain.model.TipoSenha;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.LocalDate;
import java.util.Optional;

public interface ContadorSenhaRepository extends JpaRepository<ContadorSenha, Long> {

    /**
     * Lock pessimista: duas recepções emitindo ao mesmo tempo são serializadas aqui,
     * garantindo códigos únicos e sem buracos.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ContadorSenha> findByTipoAndDataReferencia(TipoSenha tipo, LocalDate dataReferencia);
}
