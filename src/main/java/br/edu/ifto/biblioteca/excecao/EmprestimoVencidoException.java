package br.edu.ifto.biblioteca.excecao;

import java.time.LocalDate;

public class EmprestimoVencidoException extends RenovacaoException {

    public EmprestimoVencidoException(Long id, LocalDate dataVencimento) {
        super("Empréstimo " + id + " venceu em " + dataVencimento + " e não pode mais ser renovado");
    }
}
