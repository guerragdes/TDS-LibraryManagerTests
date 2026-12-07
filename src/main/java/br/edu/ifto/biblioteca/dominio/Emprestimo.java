package br.edu.ifto.biblioteca.dominio;

import java.time.LocalDate;

public class Emprestimo {

    private final Long id;
    private final String usuario;
    private final String livro;
    private final LocalDate dataEmprestimo;
    private LocalDate dataVencimento;
    private int quantidadeRenovacoes;
    private boolean devolvido;

    public Emprestimo(Long id, String usuario, String livro, LocalDate dataEmprestimo, LocalDate dataVencimento) {
        this.id = id;
        this.usuario = usuario;
        this.livro = livro;
        this.dataEmprestimo = dataEmprestimo;
        this.dataVencimento = dataVencimento;
    }

    public void renovar(int dias) {
        dataVencimento = dataVencimento.plusDays(dias);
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
