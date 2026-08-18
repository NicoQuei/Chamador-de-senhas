package br.com.chamador.application.service;

import br.com.chamador.application.dto.AtendimentoHistoricoResponse;
import br.com.chamador.application.dto.FiltroHistorico;
import br.com.chamador.application.dto.HistoricoResponse;
import br.com.chamador.application.dto.PaginaResponse;
import br.com.chamador.application.dto.ResumoHistoricoResponse;
import br.com.chamador.config.ChamadorProperties;
import br.com.chamador.domain.model.Documentos;
import br.com.chamador.domain.model.Guiche;
import br.com.chamador.domain.model.Senha;
import br.com.chamador.domain.repository.SenhaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Consulta do histórico de atendimentos.
 *
 * <p>Tudo aqui é paginado e agregado no banco. Nenhum caminho desta classe carrega a
 * base inteira em memória — é o que permite a tela funcionar igual com mil ou com um
 * milhão de atendimentos.</p>
 */
@Service
public class HistoricoService {

    private final SenhaRepository senhaRepository;
    private final ChamadorProperties properties;

    public HistoricoService(SenhaRepository senhaRepository, ChamadorProperties properties) {
        this.senhaRepository = senhaRepository;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public HistoricoResponse consultar(FiltroHistorico filtro, int pagina, int tamanho) {
        String busca = filtro.buscaNormalizada();
        String servico = filtro.servicoNormalizado();

        PageRequest paginacao = PageRequest.of(
                Math.max(pagina, 0),
                FiltroHistorico.tamanhoValido(tamanho),
                Sort.by(Sort.Direction.DESC, "criadoEm").and(Sort.by(Sort.Direction.DESC, "id")));

        Page<Senha> resultado = senhaRepository.buscarHistorico(
                filtro.de(), filtro.ate(), filtro.tipo(), filtro.status(),
                filtro.guicheId(), servico, busca, paginacao);

        ResumoHistoricoResponse resumo = senhaRepository.resumirHistorico(
                filtro.de(), filtro.ate(), filtro.tipo(), filtro.status(),
                filtro.guicheId(), servico, busca);

        return new HistoricoResponse(PaginaResponse.de(resultado, this::paraResponse), resumo);
    }

    /** Serviços já registrados, para o filtro não depender só da configuração vigente. */
    @Transactional(readOnly = true)
    public List<String> servicosUsados() {
        return senhaRepository.listarServicosUsados();
    }

    private AtendimentoHistoricoResponse paraResponse(Senha senha) {
        Guiche guiche = senha.getGuiche();
        return new AtendimentoHistoricoResponse(
                senha.getId(),
                senha.getDataReferencia(),
                senha.getCodigo(),
                senha.getTipo(),
                senha.prioritaria(),
                senha.getStatus(),
                senha.getStatus().getDescricao(),
                senha.getCliente(),
                Documentos.mascararCpf(senha.getCpf()),
                Documentos.formatarTelefone(senha.getTelefone()),
                Documentos.paraWhatsapp(senha.getTelefone(), properties.whatsapp().ddi()),
                senha.getServico(),
                guiche != null ? guiche.getNome() : null,
                senha.getAtendente(),
                senha.getVezesChamada(),
                senha.getCriadoEm(),
                senha.getChamadoEm(),
                senha.getEncerradoEm(),
                senha.getEsperaSegundos(),
                senha.getAtendimentoSegundos(),
                senha.anonimizada()
        );
    }
}
