package br.edu.ifto.biblioteca.excecao;

/**
 * Superclasse de todas as exceções de negócio da renovação.
 * Permite que quem chama o serviço trate "qualquer renovação inválida" com um único catch.
 */
public abstract class RenovacaoException extends RuntimeException {

    protected RenovacaoException(String mensagem) {
        super(mensagem);
    }
}
