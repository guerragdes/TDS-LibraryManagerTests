package br.edu.ifto.biblioteca.dominio;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Representa o empréstimo de um livro para um usuário.
 * <p>
 * Além dos dados, a entidade concentra as regras que dependem apenas do seu
 * próprio estado (está vencido? atingiu o limite? já foi devolvido?), deixando
 * o serviço responsável apenas por orquestrar a operação de renovação.
 */
public class Emprestimo {

    private final Long id;
    private final String usuario;
    private final String livro;
    private final LocalDate dataEmprestimo;
    private LocalDate dataVencimento;
    private int quantidadeRenovacoes;
    private boolean devolvido;

    public Emprestimo(Long id, String usuario, String livro, LocalDate dataEmprestimo, LocalDate dataVencimento) {
        this.id = Objects.requireNonNull(id, "id é obrigatório");
        this.usuario = Objects.requireNonNull(usuario, "usuario é obrigatório");
        this.livro = Objects.requireNonNull(livro, "livro é obrigatório");
        this.dataEmprestimo = Objects.requireNonNull(dataEmprestimo, "dataEmprestimo é obrigatória");
        this.dataVencimento = Objects.requireNonNull(dataVencimento, "dataVencimento é obrigatória");
    }

    /** Vencido = a data de referência é POSTERIOR ao vencimento (no próprio dia ainda não está vencido). */
    public boolean estaVencidoEm(LocalDate dataReferencia) {
        return dataReferencia.isAfter(dataVencimento);
    }

    public boolean atingiuLimiteDeRenovacoes(int limite) {
        return quantidadeRenovacoes >= limite;
    }

    /** Estende o vencimento a partir da data de vencimento atual e contabiliza a renovação. */
    public void renovar(int diasAdicionais) {
        dataVencimento = dataVencimento.plusDays(diasAdicionais);
        quantidadeRenovacoes++;
    }

    public void registrarDevolucao() {
        devolvido = true;
    }

    public Long getId() { return id; }
    public String getUsuario() { return usuario; }
    public String getLivro() { return livro; }
    public LocalDate getDataEmprestimo() { return dataEmprestimo; }
    public LocalDate getDataVencimento() { return dataVencimento; }
    public int getQuantidadeRenovacoes() { return quantidadeRenovacoes; }
    public boolean isDevolvido() { return devolvido; }
}
