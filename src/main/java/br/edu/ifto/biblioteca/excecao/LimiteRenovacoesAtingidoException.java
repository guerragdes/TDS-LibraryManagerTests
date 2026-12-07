package br.edu.ifto.biblioteca.excecao;

public class LimiteRenovacoesAtingidoException extends RenovacaoException {

    public LimiteRenovacoesAtingidoException(Long id, int limite) {
        super("Empréstimo " + id + " já atingiu o limite de " + limite + " renovações");
    }
}
