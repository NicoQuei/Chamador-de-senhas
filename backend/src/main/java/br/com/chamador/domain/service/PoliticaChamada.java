package br.com.chamador.domain.service;

import br.com.chamador.domain.model.Senha;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * Regra que decide qual senha é a próxima da fila.
 *
 * <p>Prioridade não pode simplesmente "furar" a fila para sempre: se houver fluxo contínuo
 * de senhas prioritárias, as normais nunca seriam atendidas. A política aplicada é a
 * proporção usada em agências e postos públicos: a cada <em>N</em> senhas prioritárias
 * chamadas em sequência, a próxima obrigatoriamente é normal (se houver alguma esperando).</p>
 *
 * <p>Exemplo com {@code proporcao = 2}: P, P, N, P, P, N, ...</p>
 *
 * <p>Classe sem dependência de framework — é o coração da regra e precisa ser testável
 * isoladamente.</p>
 */
public class PoliticaChamada {

    private final int proporcaoPrioridade;

    public PoliticaChamada(int proporcaoPrioridade) {
        this.proporcaoPrioridade = proporcaoPrioridade;
    }

    /**
     * @param proximaPrioridade    senha prioritária mais antiga aguardando, se houver
     * @param proximaNormal        senha normal mais antiga aguardando, se houver
     * @param prioridadesSeguidas  quantas senhas prioritárias foram chamadas em sequência até agora
     * @return a senha que deve ser chamada, ou vazio se a fila estiver vazia
     */
    public Optional<Senha> escolherProxima(Senha proximaPrioridade,
                                           Senha proximaNormal,
                                           int prioridadesSeguidas) {
        if (proximaPrioridade == null && proximaNormal == null) {
            return Optional.empty();
        }
        if (proximaNormal == null) {
            return Optional.of(proximaPrioridade);
        }
        if (proximaPrioridade == null) {
            return Optional.of(proximaNormal);
        }

        // Proporção desligada: atende por ordem de chegada pura.
        if (proporcaoPrioridade <= 0) {
            return Optional.of(
                    proximaPrioridade.getCriadoEm().isAfter(proximaNormal.getCriadoEm())
                            ? proximaNormal
                            : proximaPrioridade);
        }

        // Cota de prioridades consecutivas estourada: a vez é da fila normal.
        if (prioridadesSeguidas >= proporcaoPrioridade) {
            return Optional.of(proximaNormal);
        }
        return Optional.of(proximaPrioridade);
    }

    /**
     * Projeta a ordem completa em que as senhas aguardando seriam chamadas.
     *
     * <p>Usada para dizer ao cliente quantas pessoas estão realmente na frente dele —
     * contar só a própria fila mentiria, porque as duas filas se intercalam.</p>
     *
     * @param prioridade          prioritárias aguardando, da mais antiga para a mais nova
     * @param normal              normais aguardando, da mais antiga para a mais nova
     * @param prioridadesSeguidas prioritárias já chamadas em sequência antes desta projeção
     */
    public List<Senha> simularOrdemDeChamada(List<Senha> prioridade,
                                             List<Senha> normal,
                                             int prioridadesSeguidas) {
        Deque<Senha> filaPrioridade = new ArrayDeque<>(prioridade);
        Deque<Senha> filaNormal = new ArrayDeque<>(normal);
        List<Senha> ordem = new ArrayList<>(filaPrioridade.size() + filaNormal.size());
        int seguidas = prioridadesSeguidas;

        while (!filaPrioridade.isEmpty() || !filaNormal.isEmpty()) {
            Optional<Senha> escolhida = escolherProxima(filaPrioridade.peek(), filaNormal.peek(), seguidas);
            if (escolhida.isEmpty()) {
                break;
            }
            Senha senha = escolhida.get();
            if (senha.prioritaria()) {
                filaPrioridade.poll();
                seguidas++;
            } else {
                filaNormal.poll();
                seguidas = 0;
            }
            ordem.add(senha);
        }
        return ordem;
    }

    public int getProporcaoPrioridade() {
        return proporcaoPrioridade;
    }
}
