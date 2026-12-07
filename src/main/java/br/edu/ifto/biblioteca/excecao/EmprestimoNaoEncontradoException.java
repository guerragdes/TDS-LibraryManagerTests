package br.edu.ifto.biblioteca.excecao;

public class EmprestimoNaoEncontradoException extends RuntimeException {

    public EmprestimoNaoEncontradoException(Long id) {
        super("Empréstimo não encontrado: id=" + id);
    }
}
