package br.edu.ifto.biblioteca.servico;

import br.edu.ifto.biblioteca.dominio.Emprestimo;
import br.edu.ifto.biblioteca.excecao.EmprestimoNaoEncontradoException;
import br.edu.ifto.biblioteca.repositorio.EmprestimoRepositorioEmMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Renovação de Empréstimos")
class RenovacaoServiceTest {

    private static final ZoneId FUSO = ZoneId.of("America/Araguaina");
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 7);

    private EmprestimoRepositorioEmMemoria repositorio;
    private RenovacaoService service;

    @BeforeEach
    void configurar() {
        repositorio = new EmprestimoRepositorioEmMemoria();
        Clock relogioFixo = Clock.fixed(HOJE.atStartOfDay(FUSO).toInstant(), FUSO);
        service = new RenovacaoService(repositorio, relogioFixo);
    }

    @Test
    @DisplayName("Renovação válida: antes do vencimento, estende o prazo em 7 dias e conta 1 renovação")
    void deveRenovarEmprestimoAntesDoVencimento() {
        LocalDate vencimento = HOJE.plusDays(3);
        repositorio.salvar(new Emprestimo(1L, "Maria", "Dom Casmurro", HOJE.minusDays(11), vencimento));

        Emprestimo renovado = service.renovar(1L);

        assertEquals(vencimento.plusDays(7), renovado.getDataVencimento());
        assertEquals(1, renovado.getQuantidadeRenovacoes());
    }

    @Test
    @DisplayName("Empréstimo inexistente: lança EmprestimoNaoEncontradoException")
    void naoDeveRenovarEmprestimoInexistente() {
        assertThrows(EmprestimoNaoEncontradoException.class, () -> service.renovar(99L));
    }
}
