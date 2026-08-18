package br.com.chamador.api.controller;

import br.com.chamador.application.dto.FiltroHistorico;
import br.com.chamador.application.dto.HistoricoResponse;
import br.com.chamador.application.service.HistoricoService;
import br.com.chamador.application.service.RetencaoService;
import br.com.chamador.config.ChamadorProperties;
import br.com.chamador.domain.model.StatusSenha;
import br.com.chamador.domain.model.TipoSenha;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Histórico de atendimentos e manutenção da base. */
@RestController
@RequestMapping("/api/historico")
public class HistoricoController {

    private final HistoricoService historicoService;
    private final RetencaoService retencaoService;
    private final ChamadorProperties properties;

    public HistoricoController(HistoricoService historicoService,
                               RetencaoService retencaoService,
                               ChamadorProperties properties) {
        this.historicoService = historicoService;
        this.retencaoService = retencaoService;
        this.properties = properties;
    }

    /**
     * Página do histórico. Todos os filtros são opcionais.
     *
     * <p>O tamanho da página é limitado no servidor — a URL não consegue pedir a base
     * inteira de uma vez.</p>
     */
    @GetMapping
    public HistoricoResponse consultar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(required = false) TipoSenha tipo,
            @RequestParam(required = false) StatusSenha status,
            @RequestParam(required = false) Long guicheId,
            @RequestParam(required = false) String servico,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "25") int tamanho) {

        FiltroHistorico filtro =
                new FiltroHistorico(de, ate, tipo, status, guicheId, servico, busca);
        return historicoService.consultar(filtro, pagina, tamanho);
    }

    /** Serviços já registrados na base — o filtro não deve depender só da config atual. */
    @GetMapping("/servicos")
    public List<String> servicos() {
        return historicoService.servicosUsados();
    }

    /**
     * Modelo da mensagem de WhatsApp.
     *
     * <p>Vai uma vez para a tela, que substitui os marcadores por linha. Mandar o texto
     * já montado em cada uma das 25 linhas da página repetiria o mesmo parágrafo 25 vezes
     * no JSON sem necessidade.</p>
     */
    @GetMapping("/whatsapp")
    public ChamadorProperties.Whatsapp whatsapp() {
        return properties.whatsapp();
    }

    /**
     * Política de retenção vigente.
     *
     * <p>A tela de histórico usa isto para descrever o que de fato acontece com os dados,
     * em vez de repetir um texto fixo que pode divergir da configuração.</p>
     */
    @GetMapping("/retencao")
    public RetencaoService.Politica retencao() {
        return retencaoService.politica();
    }

    /**
     * Dispara a limpeza agora, sem esperar o horário agendado.
     *
     * <p>Não faz nada se a retenção estiver desligada, que é a configuração desta
     * instalação.</p>
     */
    @PostMapping("/retencao/executar")
    public RetencaoService.Resultado executarRetencao() {
        return retencaoService.executar();
    }
}
