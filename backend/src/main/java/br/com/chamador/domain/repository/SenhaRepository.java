package br.com.chamador.domain.repository;

import br.com.chamador.application.dto.ResumoHistoricoResponse;
import br.com.chamador.domain.model.Senha;
import br.com.chamador.domain.model.StatusSenha;
import br.com.chamador.domain.model.TipoSenha;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SenhaRepository extends JpaRepository<Senha, Long> {

    /** Senha mais antiga aguardando dentro de um tipo. */
    Optional<Senha> findFirstByDataReferenciaAndStatusAndTipoOrderByCriadoEmAsc(
            LocalDate dataReferencia, StatusSenha status, TipoSenha tipo);

    List<Senha> findByDataReferenciaAndStatusOrderByCriadoEmAsc(
            LocalDate dataReferencia, StatusSenha status);

    /** Senha que está ocupando um guichê no momento. */
    Optional<Senha> findFirstByGuicheIdAndStatusInOrderByChamadoEmDesc(
            Long guicheId, List<StatusSenha> status);

    /** Últimas senhas chamadas no dia — alimenta o painel e o cálculo da proporção. */
    @Query("""
            select s from Senha s
              left join fetch s.guiche
             where s.dataReferencia = :data
               and s.chamadoEm is not null
             order by s.chamadoEm desc, s.id desc
            """)
    List<Senha> buscarUltimasChamadas(@Param("data") LocalDate data, Pageable pageable);

    /** Base do cálculo de indicadores do dia. */
    List<Senha> findByDataReferencia(LocalDate dataReferencia);

    /**
     * Tempo médio de atendimento do dia, agregado no banco.
     *
     * <p>Fica no caminho quente: toda senha emitida consulta isso para estimar a espera.
     * Antes carregava as linhas do dia em memória a cada emissão.</p>
     */
    @Query("""
            select coalesce(avg(s.atendimentoSegundos), 0D)
              from Senha s
             where s.dataReferencia = :data
               and s.status = br.com.chamador.domain.model.StatusSenha.FINALIZADA
               and s.atendimentoSegundos is not null
            """)
    Double mediaAtendimentoDoDia(@Param("data") LocalDate data);

    long countByDataReferencia(LocalDate dataReferencia);

    long countByDataReferenciaAndStatus(LocalDate dataReferencia, StatusSenha status);

    long countByDataReferenciaAndStatusAndTipo(
            LocalDate dataReferencia, StatusSenha status, TipoSenha tipo);

    /** Histórico de atendimentos de um guichê no dia. */
    List<Senha> findByDataReferenciaAndGuicheIdAndChamadoEmNotNullOrderByChamadoEmDesc(
            LocalDate dataReferencia, Long guicheId, Pageable pageable);

    // ------------------------------------------------------------------
    // Histórico geral
    // ------------------------------------------------------------------

    /**
     * Página do histórico com filtros opcionais.
     *
     * <p>Cada filtro nulo se anula no {@code where} — um único método cobre todas as
     * combinações da tela sem montar consulta dinâmica. A paginação é do banco: o
     * navegador nunca recebe mais que uma página, independentemente do tamanho da base.</p>
     *
     * @param busca dígitos de CPF ou trecho do nome, já normalizado pelo serviço
     */
    @Query(value = """
            select s from Senha s
              left join fetch s.guiche
             where (:de is null or s.dataReferencia >= :de)
               and (:ate is null or s.dataReferencia <= :ate)
               and (:tipo is null or s.tipo = :tipo)
               and (:status is null or s.status = :status)
               and (:guicheId is null or s.guiche.id = :guicheId)
               and (:servico is null or s.servico = :servico)
               and (:busca is null
                    or s.cpf = :busca
                    or lower(s.cliente) like lower(concat('%', :busca, '%')))
            """,
            countQuery = """
            select count(s) from Senha s
             where (:de is null or s.dataReferencia >= :de)
               and (:ate is null or s.dataReferencia <= :ate)
               and (:tipo is null or s.tipo = :tipo)
               and (:status is null or s.status = :status)
               and (:guicheId is null or s.guiche.id = :guicheId)
               and (:servico is null or s.servico = :servico)
               and (:busca is null
                    or s.cpf = :busca
                    or lower(s.cliente) like lower(concat('%', :busca, '%')))
            """)
    Page<Senha> buscarHistorico(@Param("de") LocalDate de,
                                @Param("ate") LocalDate ate,
                                @Param("tipo") TipoSenha tipo,
                                @Param("status") StatusSenha status,
                                @Param("guicheId") Long guicheId,
                                @Param("servico") String servico,
                                @Param("busca") String busca,
                                Pageable pageable);

    /**
     * Totais do mesmo recorte, calculados no banco.
     *
     * <p>Agregar em SQL é o que permite mostrar o resumo de um ano inteiro sem carregar
     * as linhas — possível porque as durações estão gravadas em coluna.</p>
     */
    @Query("""
            select new br.com.chamador.application.dto.ResumoHistoricoResponse(
                     count(s),
                     sum(case when s.status = br.com.chamador.domain.model.StatusSenha.FINALIZADA then 1L else 0L end),
                     sum(case when s.status = br.com.chamador.domain.model.StatusSenha.NAO_COMPARECEU then 1L else 0L end),
                     sum(case when s.status = br.com.chamador.domain.model.StatusSenha.CANCELADA then 1L else 0L end),
                     sum(case when s.tipo = br.com.chamador.domain.model.TipoSenha.PRIORIDADE then 1L else 0L end),
                     sum(case when s.tipo = br.com.chamador.domain.model.TipoSenha.NORMAL then 1L else 0L end),
                     coalesce(avg(s.esperaSegundos), 0D),
                     coalesce(avg(s.atendimentoSegundos), 0D))
              from Senha s
             where (:de is null or s.dataReferencia >= :de)
               and (:ate is null or s.dataReferencia <= :ate)
               and (:tipo is null or s.tipo = :tipo)
               and (:status is null or s.status = :status)
               and (:guicheId is null or s.guiche.id = :guicheId)
               and (:servico is null or s.servico = :servico)
               and (:busca is null
                    or s.cpf = :busca
                    or lower(s.cliente) like lower(concat('%', :busca, '%')))
            """)
    ResumoHistoricoResponse resumirHistorico(@Param("de") LocalDate de,
                                             @Param("ate") LocalDate ate,
                                             @Param("tipo") TipoSenha tipo,
                                             @Param("status") StatusSenha status,
                                             @Param("guicheId") Long guicheId,
                                             @Param("servico") String servico,
                                             @Param("busca") String busca);

    /** Serviços que aparecem no histórico — alimenta o filtro sem depender da config atual. */
    @Query("select distinct s.servico from Senha s where s.servico is not null order by s.servico")
    List<String> listarServicosUsados();

    // ------------------------------------------------------------------
    // Retenção
    // ------------------------------------------------------------------

    /** Senhas antigas que ainda têm dado pessoal. Paginado para não carregar tudo de uma vez. */
    @Query("""
            select s from Senha s
             where s.dataReferencia < :limite
               and s.anonimizadoEm is null
             order by s.dataReferencia asc
            """)
    List<Senha> buscarParaAnonimizar(@Param("limite") LocalDate limite, Pageable pageable);

    long countByDataReferenciaLessThanAndAnonimizadoEmIsNull(LocalDate limite);

    @Modifying
    @Query("delete from Senha s where s.dataReferencia < :limite")
    int excluirAnterioresA(@Param("limite") LocalDate limite);
}
