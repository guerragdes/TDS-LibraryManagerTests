package br.edu.ifto.biblioteca.servico;

import br.edu.ifto.biblioteca.dominio.Emprestimo;
import br.edu.ifto.biblioteca.excecao.EmprestimoJaDevolvidoException;
import br.edu.ifto.biblioteca.excecao.EmprestimoNaoEncontradoException;
import br.edu.ifto.biblioteca.excecao.EmprestimoVencidoException;
import br.edu.ifto.biblioteca.excecao.LimiteRenovacoesAtingidoException;
import br.edu.ifto.biblioteca.repositorio.EmprestimoRepositorioEmMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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

    @ParameterizedTest(name = "vencido há {0} dia(s)")
    @ValueSource(ints = {1, 2, 15, 30})
    @DisplayName("Renovação após vencimento: lança EmprestimoVencidoException e não altera o empréstimo")
    void naoDeveRenovarEmprestimoVencido(int diasDeAtraso) {
        LocalDate vencimento = HOJE.minusDays(diasDeAtraso);
        repositorio.salvar(new Emprestimo(2L, "João", "O Cortiço", vencimento.minusDays(14), vencimento));

        assertThrows(EmprestimoVencidoException.class, () -> service.renovar(2L));

        Emprestimo naoAlterado = repositorio.buscarPorId(2L).orElseThrow();
        assertEquals(vencimento, naoAlterado.getDataVencimento());
        assertEquals(0, naoAlterado.getQuantidadeRenovacoes());
    }

    @Test
    @DisplayName("Limite de renovações atingido: a 3ª renovação lança LimiteRenovacoesAtingidoException")
    void naoDeveRenovarQuandoLimiteForAtingido() {
        LocalDate vencimento = HOJE.plusDays(1);
        repositorio.salvar(new Emprestimo(3L, "Ana", "Iracema", HOJE.minusDays(13), vencimento));
        service.renovar(3L);
        service.renovar(3L);

        assertThrows(LimiteRenovacoesAtingidoException.class, () -> service.renovar(3L));

        Emprestimo naoAlterado = repositorio.buscarPorId(3L).orElseThrow();
        assertEquals(2, naoAlterado.getQuantidadeRenovacoes());
        assertEquals(vencimento.plusDays(14), naoAlterado.getDataVencimento());
    }

    @Test
    @DisplayName("Renovação inválida: empréstimo já devolvido lança EmprestimoJaDevolvidoException")
    void naoDeveRenovarEmprestimoJaDevolvido() {
        Emprestimo devolvido = new Emprestimo(4L, "Pedro", "Vidas Secas", HOJE.minusDays(5), HOJE.plusDays(9));
        devolvido.registrarDevolucao();
        repositorio.salvar(devolvido);

        assertThrows(EmprestimoJaDevolvidoException.class, () -> service.renovar(4L));
    }

    @Test
    @DisplayName("Renovação inválida: id nulo lança IllegalArgumentException")
    void naoDeveRenovarComIdNulo() {
        assertThrows(IllegalArgumentException.class, () -> service.renovar(null));
    }
}
