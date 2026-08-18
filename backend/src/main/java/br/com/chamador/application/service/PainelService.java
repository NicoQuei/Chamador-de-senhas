package br.com.chamador.application.service;

import br.com.chamador.application.dto.PainelResponse;
import br.com.chamador.application.dto.SenhaPainelResponse;
import br.com.chamador.application.mapper.SenhaMapper;
import br.com.chamador.config.ChamadorProperties;
import br.com.chamador.domain.model.Guiche;
import br.com.chamador.domain.model.Senha;
import br.com.chamador.domain.model.StatusSenha;
import br.com.chamador.domain.repository.GuicheRepository;
import br.com.chamador.domain.repository.SenhaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Monta o estado exibido na TV.
 *
 * <p>Usa exclusivamente {@code SenhaPainelResponse}: o painel é tela pública e não deve
 * receber CPF, telefone nem observações.</p>
 */
@Service
public class PainelService {

    private static final List<StatusSenha> OCUPANDO_GUICHE =
            List.of(StatusSenha.CHAMADA, StatusSenha.EM_ATENDIMENTO);

    private final SenhaRepository senhaRepository;
    private final GuicheRepository guicheRepository;
    private final ChamadorProperties properties;
    private final SenhaMapper mapper;

    public PainelService(SenhaRepository senhaRepository,
                         GuicheRepository guicheRepository,
                         ChamadorProperties properties,
                         SenhaMapper mapper) {
        this.senhaRepository = senhaRepository;
        this.guicheRepository = guicheRepository;
        this.properties = properties;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PainelResponse montar() {
        LocalDate hoje = LocalDate.now();
        int historico = properties.tamanhoHistoricoPainel();

        // Busca com folga: rechamadas repetem a mesma senha e precisam ser deduplicadas.
        List<Senha> chamadas = senhaRepository.buscarUltimasChamadas(
                hoje, PageRequest.of(0, (historico + 1) * 2));

        List<Senha> distintas = new ArrayList<>();
        Set<Long> vistas = new HashSet<>();
        for (Senha senha : chamadas) {
            if (vistas.add(senha.getId())) {
                distintas.add(senha);
            }
        }

        SenhaPainelResponse atual = distintas.isEmpty() ? null : mapper.paraPainel(distintas.get(0));
        List<SenhaPainelResponse> anteriores = distintas.stream()
                .skip(1)
                .limit(historico)
                .map(mapper::paraPainel)
                .toList();

        List<PainelResponse.GuichePainelResponse> guiches =
                guicheRepository.findByAtivoTrueOrderByNomeAsc().stream()
                        .map(this::comSenhaAtual)
                        .toList();

        long aguardando = senhaRepository.countByDataReferenciaAndStatus(hoje, StatusSenha.AGUARDANDO);

        return new PainelResponse(atual, anteriores, guiches, aguardando, LocalDateTime.now());
    }

    private PainelResponse.GuichePainelResponse comSenhaAtual(Guiche guiche) {
        Senha atual = senhaRepository
                .findFirstByGuicheIdAndStatusInOrderByChamadoEmDesc(guiche.getId(), OCUPANDO_GUICHE)
                .orElse(null);
        return mapper.paraPainel(guiche, atual);
    }
}
