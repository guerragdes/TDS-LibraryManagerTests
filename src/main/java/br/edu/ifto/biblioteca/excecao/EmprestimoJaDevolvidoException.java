package br.edu.ifto.biblioteca.excecao;

public class EmprestimoJaDevolvidoException extends RuntimeException {

    public EmprestimoJaDevolvidoException(Long id) {
        super("Empréstimo " + id + " já foi devolvido e não pode ser renovado");
    }
}
