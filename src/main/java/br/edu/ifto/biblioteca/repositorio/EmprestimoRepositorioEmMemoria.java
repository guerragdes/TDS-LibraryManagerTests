package br.edu.ifto.biblioteca.repositorio;

import br.edu.ifto.biblioteca.dominio.Emprestimo;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Implementação simples, em memória (HashMap), usada no projeto e nos testes. */
public class EmprestimoRepositorioEmMemoria implements EmprestimoRepositorio {

    private final Map<Long, Emprestimo> dados = new HashMap<>();

    @Override
    public void salvar(Emprestimo emprestimo) {
        dados.put(emprestimo.getId(), emprestimo);
    }

    @Override
    public Optional<Emprestimo> buscarPorId(Long id) {
        return Optional.ofNullable(dados.get(id));
    }
}
