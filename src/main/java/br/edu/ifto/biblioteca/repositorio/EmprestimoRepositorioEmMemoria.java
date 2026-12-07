package br.edu.ifto.biblioteca.repositorio;

import br.edu.ifto.biblioteca.dominio.Emprestimo;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class EmprestimoRepositorioEmMemoria {

    private final Map<Long, Emprestimo> dados = new HashMap<>();

    public void salvar(Emprestimo emprestimo) {
        dados.put(emprestimo.getId(), emprestimo);
    }

    public Optional<Emprestimo> buscarPorId(Long id) {
        return Optional.ofNullable(dados.get(id));
    }
}
