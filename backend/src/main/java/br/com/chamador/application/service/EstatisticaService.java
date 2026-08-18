package br.com.chamador.application.service;

import br.com.chamador.application.dto.EstatisticasResponse;
import br.com.chamador.config.ChamadorProperties;
import br.com.chamador.domain.model.Senha;
import br.com.chamador.domain.model.StatusSenha;
import br.com.chamador.domain.model.TipoSenha;
import br.com.chamador.domain.repository.GuicheRepository;
import br.com.chamador.domain.repository.SenhaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** Indicadores do dia e previsão de espera. */
@Service
public class EstatisticaService {

    private final SenhaRepository senhaRepository;
    private final GuicheRepository guicheRepository;
    private final ChamadorProperties properties;

    public EstatisticaService(SenhaRepository senhaRepository,
                              GuicheRepository guicheRepository,
                              ChamadorProperties properties) {
        this.senhaRepository = senhaRepository;
        this.guicheRepository = guicheRepository;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public EstatisticasResponse doDia() {
        LocalDate hoje = LocalDate.now();
        List<Senha> senhas = senhaRepository.findByDataReferencia(hoje);

        long aguardandoPrioridade = contar(senhas, StatusSenha.AGUARDANDO, TipoSenha.PRIORIDADE);
        long aguardandoNormal = contar(senhas, StatusSenha.AGUARDANDO, TipoSenha.NORMAL);

        return new EstatisticasResponse(
                hoje,
                senhas.size(),
                aguardandoPrioridade + aguardandoNormal,
                aguardandoPrioridade,
                aguardandoNormal,
                contar(senhas, StatusSenha.CHAMADA, null) + contar(senhas, StatusSenha.EM_ATENDIMENTO, null),
                contar(senhas, StatusSenha.FINALIZADA, null),
                contar(senhas, StatusSenha.NAO_COMPARECEU, null),
                contar(senhas, StatusSenha.CANCELADA, null),
                mediaEsperaSegundos(senhas),
                mediaAtendimentoSegundos(senhas)
        );
    }

    /**
     * Previsão de espera para quem está na posição informada (base 0).
     *
     * <p>Usa o tempo médio de atendimento observado no dia, dividido pelo número de
     * guichês ativos. Sem histórico, cai no valor configurado.</p>
     */
    @Transactional(readOnly = true)
    public int previsaoEsperaMinutos(int posicaoNaFila) {
        if (posicaoNaFila < 0) {
            return 0;
        }
        Double media = senhaRepository.mediaAtendimentoDoDia(LocalDate.now());
        long medioSegundos = media == null ? 0L : media.longValue();
        if (medioSegundos <= 0) {
            medioSegundos = properties.previsaoPadraoMinutos() * 60L;
        }
        int guiches = Math.max(1, guicheRepository.findByAtivoTrueOrderByNomeAsc().size());
        double segundos = (double) (posicaoNaFila + 1) * medioSegundos / guiches;
        return (int) Math.ceil(segundos / 60d);
    }

    private long contar(List<Senha> senhas, StatusSenha status, TipoSenha tipo) {
        return senhas.stream()
                .filter(s -> s.getStatus() == status)
                .filter(s -> tipo == null || s.getTipo() == tipo)
                .count();
    }

    /* As médias do dia usam as durações já gravadas na senha; a lista aqui é a do
       próprio dia, então percorrer em memória é barato e evita uma segunda ida ao banco. */
    private long mediaEsperaSegundos(List<Senha> senhas) {
        return (long) senhas.stream()
                .filter(s -> s.getEsperaSegundos() != null)
                .mapToLong(Senha::getEsperaSegundos)
                .average()
                .orElse(0d);
    }

    private long mediaAtendimentoSegundos(List<Senha> senhas) {
        return (long) senhas.stream()
                .filter(s -> s.getStatus() == StatusSenha.FINALIZADA)
                .filter(s -> s.getAtendimentoSegundos() != null)
                .mapToLong(Senha::getAtendimentoSegundos)
                .average()
                .orElse(0d);
    }
}
