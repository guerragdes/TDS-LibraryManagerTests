package br.edu.ifto.biblioteca.servico;

import br.edu.ifto.biblioteca.dominio.Emprestimo;
import br.edu.ifto.biblioteca.excecao.EmprestimoJaDevolvidoException;
import br.edu.ifto.biblioteca.excecao.EmprestimoNaoEncontradoException;
import br.edu.ifto.biblioteca.excecao.EmprestimoVencidoException;
import br.edu.ifto.biblioteca.excecao.LimiteRenovacoesAtingidoException;
import br.edu.ifto.biblioteca.repositorio.EmprestimoRepositorioEmMemoria;

import java.time.Clock;
import java.time.LocalDate;

public class RenovacaoService {

    private final EmprestimoRepositorioEmMemoria repositorio;
    private final Clock relogio;

    public RenovacaoService(EmprestimoRepositorioEmMemoria repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    public Emprestimo renovar(Long idEmprestimo) {
        if (idEmprestimo == null) {
            throw new IllegalArgumentException("O id do empréstimo é obrigatório");
        }
        Emprestimo emprestimo = repositorio.buscarPorId(idEmprestimo)
                .orElseThrow(() -> new EmprestimoNaoEncontradoException(idEmprestimo));
        if (emprestimo.isDevolvido()) {
            throw new EmprestimoJaDevolvidoException(idEmprestimo);
        }
        if (LocalDate.now(relogio).isAfter(emprestimo.getDataVencimento())) {
            throw new EmprestimoVencidoException(idEmprestimo, emprestimo.getDataVencimento());
        }
        if (emprestimo.getQuantidadeRenovacoes() >= 2) {
            throw new LimiteRenovacoesAtingidoException(idEmprestimo, 2);
        }
        emprestimo.renovar(7);
        return emprestimo;
    }
}
