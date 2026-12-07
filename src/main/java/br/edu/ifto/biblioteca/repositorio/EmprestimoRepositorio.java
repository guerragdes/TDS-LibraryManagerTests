package br.edu.ifto.biblioteca.repositorio;

import br.edu.ifto.biblioteca.dominio.Emprestimo;

import java.util.Optional;

/**
 * Abstração do armazenamento de empréstimos. O serviço depende desta interface,
 * e não de uma implementação concreta, o que permite trocar a memória por um
 * banco de dados sem alterar a regra de negócio (e facilita os testes).
 */
public interface EmprestimoRepositorio {

    void salvar(Emprestimo emprestimo);

    Optional<Emprestimo> buscarPorId(Long id);
}
