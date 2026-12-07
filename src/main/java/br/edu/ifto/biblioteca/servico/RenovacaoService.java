package br.edu.ifto.biblioteca.servico;

import br.edu.ifto.biblioteca.dominio.Emprestimo;
import br.edu.ifto.biblioteca.excecao.EmprestimoJaDevolvidoException;
import br.edu.ifto.biblioteca.excecao.EmprestimoNaoEncontradoException;
import br.edu.ifto.biblioteca.excecao.EmprestimoVencidoException;
import br.edu.ifto.biblioteca.excecao.LimiteRenovacoesAtingidoException;
import br.edu.ifto.biblioteca.repositorio.EmprestimoRepositorio;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Caso de uso: renovação de empréstimos.
 * <p>
 * Regras:
 * <ul>
 *   <li>o empréstimo precisa existir;</li>
 *   <li>empréstimo já devolvido não pode ser renovado;</li>
 *   <li>só é possível renovar até a data de vencimento (inclusive);</li>
 *   <li>cada empréstimo pode ser renovado no máximo {@value #LIMITE_RENOVACOES} vezes;</li>
 *   <li>cada renovação estende o vencimento em {@value #DIAS_POR_RENOVACAO} dias.</li>
 * </ul>
 * O {@link Clock} é injetado para que "hoje" seja controlável nos testes.
 */
public class RenovacaoService {

    public static final int LIMITE_RENOVACOES = 2;
    public static final int DIAS_POR_RENOVACAO = 7;

    private final EmprestimoRepositorio repositorio;
    private final Clock relogio;

    public RenovacaoService(EmprestimoRepositorio repositorio, Clock relogio) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio é obrigatório");
        this.relogio = Objects.requireNonNull(relogio, "relogio é obrigatório");
    }

    /** Construtor de conveniência que usa o relógio do sistema. */
    public RenovacaoService(EmprestimoRepositorio repositorio) {
        this(repositorio, Clock.systemDefaultZone());
    }

    public Emprestimo renovar(Long idEmprestimo) {
        Emprestimo emprestimo = buscarEmprestimo(idEmprestimo);
        validarRenovacao(emprestimo);

        emprestimo.renovar(DIAS_POR_RENOVACAO);
        repositorio.salvar(emprestimo);
        return emprestimo;
    }

    private Emprestimo buscarEmprestimo(Long idEmprestimo) {
        if (idEmprestimo == null) {
            throw new IllegalArgumentException("O id do empréstimo é obrigatório");
        }
        return repositorio.buscarPorId(idEmprestimo)
                .orElseThrow(() -> new EmprestimoNaoEncontradoException(idEmprestimo));
    }

    /** Verifica todas as condições que tornam a renovação inválida, na ordem de prioridade. */
    private void validarRenovacao(Emprestimo emprestimo) {
        if (emprestimo.isDevolvido()) {
            throw new EmprestimoJaDevolvidoException(emprestimo.getId());
        }
        if (emprestimo.estaVencidoEm(hoje())) {
            throw new EmprestimoVencidoException(emprestimo.getId(), emprestimo.getDataVencimento());
        }
        if (emprestimo.atingiuLimiteDeRenovacoes(LIMITE_RENOVACOES)) {
            throw new LimiteRenovacoesAtingidoException(emprestimo.getId(), LIMITE_RENOVACOES);
        }
    }

    private LocalDate hoje() {
        return LocalDate.now(relogio);
    }
}
