package br.com.chamador.application.service;

import br.com.chamador.application.dto.FilaResponse;
import br.com.chamador.application.mapper.SenhaMapper;
import br.com.chamador.config.ChamadorProperties;
import br.com.chamador.domain.model.Senha;
import br.com.chamador.domain.model.StatusSenha;
import br.com.chamador.domain.model.TipoSenha;
import br.com.chamador.domain.repository.SenhaRepository;
import br.com.chamador.domain.service.PoliticaChamada;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Leitura da fila do dia.
 *
 * <p>Centraliza o que "estar na fila" significa, para que emissão, chamada e painel
 * enxerguem exatamente o mesmo estado.</p>
 */
@Service
public class FilaService {

    private static final int MARGEM_HISTORICO = 5;

    private final SenhaRepository senhaRepository;
    private final PoliticaChamada politicaChamada;
    private final ChamadorProperties properties;
    private final SenhaMapper mapper;

    public FilaService(SenhaRepository senhaRepository,
                       PoliticaChamada politicaChamada,
                       ChamadorProperties properties,
                       SenhaMapper mapper) {
        this.senhaRepository = senhaRepository;
        this.politicaChamada = politicaChamada;
        this.properties = properties;
        this.mapper = mapper;
    }

    public LocalDate hoje() {
        return LocalDate.now();
    }

    @Transactional(readOnly = true)
    public List<Senha> aguardando() {
        return senhaRepository.findByDataReferenciaAndStatusOrderByCriadoEmAsc(hoje(), StatusSenha.AGUARDANDO);
    }

    @Transactional(readOnly = true)
    public List<Senha> aguardandoPorTipo(TipoSenha tipo) {
        return aguardando().stream().filter(s -> s.getTipo() == tipo).toList();
    }

    /**
     * Quantas senhas prioritárias foram chamadas em sequência até agora.
     *
     * <p>Derivado do histórico em vez de guardado em memória: sobrevive a reinício do
     * serviço e não dessincroniza. Rechamadas da mesma senha contam uma vez só.</p>
     */
    @Transactional(readOnly = true)
    public int prioridadesConsecutivas() {
        int proporcao = politicaChamada.getProporcaoPrioridade();
        if (proporcao <= 0) {
            return 0;
        }
        List<Senha> ultimas = senhaRepository.buscarUltimasChamadas(
                hoje(), PageRequest.of(0, proporcao + MARGEM_HISTORICO));

        int seguidas = 0;
        Set<Long> jaContadas = new HashSet<>();
        for (Senha senha : ultimas) {
            if (!jaContadas.add(senha.getId())) {
                continue; // rechamada da mesma senha
            }
            if (!senha.prioritaria()) {
                break;
            }
            seguidas++;
        }
        return seguidas;
    }

    /** Próxima senha segundo a política, sem alterar nada. */
    @Transactional(readOnly = true)
    public Optional<Senha> espiarProxima() {
        LocalDate hoje = hoje();
        Senha prioridade = senhaRepository
                .findFirstByDataReferenciaAndStatusAndTipoOrderByCriadoEmAsc(
                        hoje, StatusSenha.AGUARDANDO, TipoSenha.PRIORIDADE)
                .orElse(null);
        Senha normal = senhaRepository
                .findFirstByDataReferenciaAndStatusAndTipoOrderByCriadoEmAsc(
                        hoje, StatusSenha.AGUARDANDO, TipoSenha.NORMAL)
                .orElse(null);
        return politicaChamada.escolherProxima(prioridade, normal, prioridadesConsecutivas());
    }

    /** Ordem projetada de chamada de tudo que está aguardando. */
    @Transactional(readOnly = true)
    public List<Senha> ordemPrevista() {
        List<Senha> aguardando = aguardando();
        List<Senha> prioridade = new ArrayList<>();
        List<Senha> normal = new ArrayList<>();
        for (Senha senha : aguardando) {
            (senha.prioritaria() ? prioridade : normal).add(senha);
        }
        return politicaChamada.simularOrdemDeChamada(prioridade, normal, prioridadesConsecutivas());
    }

    /** Posição (base 0) de uma senha na ordem projetada; -1 se já não está aguardando. */
    @Transactional(readOnly = true)
    public int posicaoNaFila(Long senhaId) {
        List<Senha> ordem = ordemPrevista();
        for (int i = 0; i < ordem.size(); i++) {
            if (ordem.get(i).getId().equals(senhaId)) {
                return i;
            }
        }
        return -1;
    }

    @Transactional(readOnly = true)
    public FilaResponse montarFila() {
        List<Senha> aguardando = aguardando();
        List<Senha> prioridade = aguardando.stream().filter(Senha::prioritaria).toList();
        List<Senha> normal = aguardando.stream().filter(s -> !s.prioritaria()).toList();

        List<Senha> emAtendimento = new ArrayList<>();
        emAtendimento.addAll(senhaRepository
                .findByDataReferenciaAndStatusOrderByCriadoEmAsc(hoje(), StatusSenha.CHAMADA));
        emAtendimento.addAll(senhaRepository
                .findByDataReferenciaAndStatusOrderByCriadoEmAsc(hoje(), StatusSenha.EM_ATENDIMENTO));
        emAtendimento.sort(Comparator.comparing(Senha::getChamadoEm,
                Comparator.nullsLast(Comparator.reverseOrder())));

        Senha proxima = politicaChamada
                .escolherProxima(
                        prioridade.isEmpty() ? null : prioridade.get(0),
                        normal.isEmpty() ? null : normal.get(0),
                        prioridadesConsecutivas())
                .orElse(null);

        return new FilaResponse(
                mapper.paraResponse(prioridade),
                mapper.paraResponse(normal),
                mapper.paraResponse(emAtendimento),
                mapper.paraResponse(proxima),
                properties.proporcaoPrioridade()
        );
    }
}
