package br.edu.ifto.biblioteca.servico;

import br.edu.ifto.biblioteca.dominio.Emprestimo;
import br.edu.ifto.biblioteca.excecao.EmprestimoJaDevolvidoException;
import br.edu.ifto.biblioteca.excecao.EmprestimoNaoEncontradoException;
import br.edu.ifto.biblioteca.excecao.EmprestimoVencidoException;
import br.edu.ifto.biblioteca.excecao.LimiteRenovacoesAtingidoException;
import br.edu.ifto.biblioteca.repositorio.EmprestimoRepositorioEmMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static br.edu.ifto.biblioteca.servico.RenovacaoService.DIAS_POR_RENOVACAO;
import static br.edu.ifto.biblioteca.servico.RenovacaoService.LIMITE_RENOVACOES;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes da funcionalidade de Renovação de Empréstimos (Grupo 4).
 * <p>
 * "Hoje" é fixado em 07/12/2026 por meio de um {@link Clock} fixo, para que
 * os testes sejam determinísticos (não dependam do dia em que são executados).
 */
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

    /** Cria e salva um empréstimo de 14 dias que vence na data informada. */
    private Emprestimo emprestimoComVencimentoEm(Long id, LocalDate vencimento) {
        Emprestimo emprestimo = new Emprestimo(id, "Maria", "Dom Casmurro", vencimento.minusDays(14), vencimento);
        repositorio.salvar(emprestimo);
        return emprestimo;
    }

    // ------------------------------------------------------------------ positivos

    @Nested
    @DisplayName("Cenários positivos")
    class CenariosPositivos {

        @Test
        @DisplayName("Renovação válida: antes do vencimento, estende o prazo em 7 dias e conta 1 renovação")
        void deveRenovarEmprestimoAntesDoVencimento() {
            LocalDate vencimento = HOJE.plusDays(3);
            emprestimoComVencimentoEm(1L, vencimento);

            Emprestimo renovado = service.renovar(1L);

            assertAll(
                    () -> assertEquals(vencimento.plusDays(DIAS_POR_RENOVACAO), renovado.getDataVencimento()),
                    () -> assertEquals(1, renovado.getQuantidadeRenovacoes())
            );
        }

        @ParameterizedTest(name = "vence em {0} dia(s) -> renovação permitida")
        @ValueSource(ints = {0, 1, 3, 7})
        @DisplayName("Renovação permitida em qualquer dia até o vencimento (inclusive o próprio dia)")
        void devePermitirRenovacaoAteODiaDoVencimento(int diasParaVencer) {
            LocalDate vencimento = HOJE.plusDays(diasParaVencer);
            emprestimoComVencimentoEm(1L, vencimento);

            Emprestimo renovado = service.renovar(1L);

            assertEquals(vencimento.plusDays(DIAS_POR_RENOVACAO), renovado.getDataVencimento());
        }

        @Test
        @DisplayName("Segunda renovação dentro do limite é permitida e acumula os prazos")
        void devePermitirRenovarAteOLimite() {
            LocalDate vencimento = HOJE.plusDays(1);
            emprestimoComVencimentoEm(1L, vencimento);

            service.renovar(1L);
            Emprestimo renovado = service.renovar(1L);

            assertAll(
                    () -> assertEquals(LIMITE_RENOVACOES, renovado.getQuantidadeRenovacoes()),
                    () -> assertEquals(vencimento.plusDays(2L * DIAS_POR_RENOVACAO), renovado.getDataVencimento())
            );
        }

        @Test
        @DisplayName("A renovação fica registrada no repositório")
        void deveRegistrarRenovacaoNoRepositorio() {
            LocalDate vencimento = HOJE.plusDays(5);
            emprestimoComVencimentoEm(1L, vencimento);

            service.renovar(1L);

            Emprestimo salvo = repositorio.buscarPorId(1L).orElseThrow();
            assertAll(
                    () -> assertEquals(vencimento.plusDays(DIAS_POR_RENOVACAO), salvo.getDataVencimento()),
                    () -> assertEquals(1, salvo.getQuantidadeRenovacoes())
            );
        }
    }

    // ------------------------------------------------------------------ negativos

    @Nested
    @DisplayName("Cenários negativos")
    class CenariosNegativos {

        @ParameterizedTest(name = "vencido há {0} dia(s)")
        @ValueSource(ints = {1, 2, 15, 30})
        @DisplayName("Renovação após vencimento: lança EmprestimoVencidoException e não altera o empréstimo")
        void naoDeveRenovarEmprestimoVencido(int diasDeAtraso) {
            LocalDate vencimento = HOJE.minusDays(diasDeAtraso);
            emprestimoComVencimentoEm(2L, vencimento);

            assertThrows(EmprestimoVencidoException.class, () -> service.renovar(2L));

            Emprestimo naoAlterado = repositorio.buscarPorId(2L).orElseThrow();
            assertAll(
                    () -> assertEquals(vencimento, naoAlterado.getDataVencimento()),
                    () -> assertEquals(0, naoAlterado.getQuantidadeRenovacoes())
            );
        }

        @Test
        @DisplayName("Limite de renovações atingido: a 3ª renovação lança LimiteRenovacoesAtingidoException")
        void naoDeveRenovarQuandoLimiteForAtingido() {
            LocalDate vencimento = HOJE.plusDays(1);
            emprestimoComVencimentoEm(3L, vencimento);
            for (int i = 0; i < LIMITE_RENOVACOES; i++) {
                service.renovar(3L);
            }

            LimiteRenovacoesAtingidoException erro =
                    assertThrows(LimiteRenovacoesAtingidoException.class, () -> service.renovar(3L));

            Emprestimo naoAlterado = repositorio.buscarPorId(3L).orElseThrow();
            assertAll(
                    () -> assertTrue(erro.getMessage().contains("limite de " + LIMITE_RENOVACOES)),
                    () -> assertEquals(LIMITE_RENOVACOES, naoAlterado.getQuantidadeRenovacoes()),
                    () -> assertEquals(vencimento.plusDays(2L * DIAS_POR_RENOVACAO), naoAlterado.getDataVencimento())
            );
        }

        @ParameterizedTest(name = "id = {0}")
        @ValueSource(longs = {99L, 0L, -1L})
        @DisplayName("Empréstimo inexistente: lança EmprestimoNaoEncontradoException")
        void naoDeveRenovarEmprestimoInexistente(long idInexistente) {
            emprestimoComVencimentoEm(1L, HOJE.plusDays(3)); // existe outro empréstimo, mas não o procurado

            assertThrows(EmprestimoNaoEncontradoException.class, () -> service.renovar(idInexistente));
        }

        @Test
        @DisplayName("Renovação inválida: empréstimo já devolvido lança EmprestimoJaDevolvidoException")
        void naoDeveRenovarEmprestimoJaDevolvido() {
            Emprestimo devolvido = emprestimoComVencimentoEm(4L, HOJE.plusDays(9));
            devolvido.registrarDevolucao();

            assertThrows(EmprestimoJaDevolvidoException.class, () -> service.renovar(4L));
        }

        @Test
        @DisplayName("Renovação inválida: id nulo lança IllegalArgumentException")
        void naoDeveRenovarComIdNulo() {
            assertThrows(IllegalArgumentException.class, () -> service.renovar(null));
        }
    }
}
