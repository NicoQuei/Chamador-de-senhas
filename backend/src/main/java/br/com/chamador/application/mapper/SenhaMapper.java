package br.com.chamador.application.mapper;

import br.com.chamador.application.dto.GuicheResponse;
import br.com.chamador.application.dto.PainelResponse;
import br.com.chamador.application.dto.SenhaPainelResponse;
import br.com.chamador.application.dto.SenhaResponse;
import br.com.chamador.config.ChamadorProperties;
import br.com.chamador.domain.model.Documentos;
import br.com.chamador.domain.model.Guiche;
import br.com.chamador.domain.model.Senha;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Converte entidades em DTOs.
 *
 * <p>É aqui que o CPF é mascarado e o nome é reduzido para o painel — um único ponto
 * a auditar quando o assunto é o que vaza para a tela.</p>
 */
@Component
public class SenhaMapper {

    private final ChamadorProperties properties;

    public SenhaMapper(ChamadorProperties properties) {
        this.properties = properties;
    }

    // ------------------------------------------------------------------
    // Recepção e guichê — dados do cadastro
    // ------------------------------------------------------------------

    public SenhaResponse paraResponse(Senha senha) {
        if (senha == null) {
            return null;
        }
        Guiche guiche = senha.getGuiche();
        return new SenhaResponse(
                senha.getId(),
                senha.getCodigo(),
                senha.getTipo(),
                senha.getTipo().getDescricao(),
                senha.prioritaria(),
                senha.getStatus(),
                senha.getStatus().getDescricao(),
                senha.getCliente(),
                Documentos.mascararCpf(senha.getCpf()),
                Documentos.formatarTelefone(senha.getTelefone()),
                senha.getServico(),
                senha.getObservacao(),
                guiche != null ? guiche.getId() : null,
                guiche != null ? guiche.getNome() : null,
                senha.getAtendente(),
                senha.getVezesChamada(),
                senha.getCriadoEm(),
                senha.getChamadoEm(),
                senha.getEncerradoEm(),
                senha.tempoDeEspera(LocalDateTime.now()).toSeconds()
        );
    }

    public List<SenhaResponse> paraResponse(List<Senha> senhas) {
        return senhas.stream().map(this::paraResponse).toList();
    }

    public GuicheResponse paraResponse(Guiche guiche, Senha senhaAtual) {
        return new GuicheResponse(
                guiche.getId(),
                guiche.getNome(),
                guiche.getSetor(),
                guiche.isAtivo(),
                paraResponse(senhaAtual)
        );
    }

    // ------------------------------------------------------------------
    // Painel — só o que pode aparecer numa TV pública
    // ------------------------------------------------------------------

    public SenhaPainelResponse paraPainel(Senha senha) {
        if (senha == null) {
            return null;
        }
        Guiche guiche = senha.getGuiche();
        return new SenhaPainelResponse(
                senha.getId(),
                senha.getCodigo(),
                senha.getTipo(),
                senha.prioritaria(),
                nomeParaPainel(senha.getCliente()),
                senha.getServico(),
                guiche != null ? guiche.getNome() : null,
                senha.getVezesChamada(),
                senha.getChamadoEm()
        );
    }

    public List<SenhaPainelResponse> paraPainel(List<Senha> senhas) {
        return senhas.stream().map(this::paraPainel).toList();
    }

    public PainelResponse.GuichePainelResponse paraPainel(Guiche guiche, Senha senhaAtual) {
        return new PainelResponse.GuichePainelResponse(
                guiche.getId(),
                guiche.getNome(),
                paraPainel(senhaAtual)
        );
    }

    private String nomeParaPainel(String nomeCompleto) {
        return properties.exibirNomeCompletoNoPainel()
                ? nomeCompleto
                : Documentos.nomeResumido(nomeCompleto);
    }
}
