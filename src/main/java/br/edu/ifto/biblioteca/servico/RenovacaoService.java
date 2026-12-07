package br.edu.ifto.biblioteca.servico;

import br.edu.ifto.biblioteca.dominio.Emprestimo;
import br.edu.ifto.biblioteca.excecao.EmprestimoNaoEncontradoException;
import br.edu.ifto.biblioteca.excecao.EmprestimoVencidoException;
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
        Emprestimo emprestimo = repositorio.buscarPorId(idEmprestimo)
                .orElseThrow(() -> new EmprestimoNaoEncontradoException(idEmprestimo));
        if (LocalDate.now(relogio).isAfter(emprestimo.getDataVencimento())) {
            throw new EmprestimoVencidoException(idEmprestimo, emprestimo.getDataVencimento());
        }
        emprestimo.renovar(7);
        return emprestimo;
    }
}
