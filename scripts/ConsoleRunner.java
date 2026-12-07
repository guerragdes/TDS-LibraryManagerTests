import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;

import java.io.PrintWriter;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectPackage;
import static org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder.request;

/**
 * Executor de testes em linha de comando (alternativa ao "mvn test" quando o Maven
 * não está instalado). Usa a JUnit Platform Launcher API para descobrir e executar
 * todos os testes do pacote br.edu.ifto.biblioteca, imprimindo uma árvore com os
 * nomes definidos em @DisplayName e um resumo final.
 */
public class ConsoleRunner {

    public static void main(String[] args) {
        LauncherDiscoveryRequest req = request()
                .selectors(selectPackage("br.edu.ifto.biblioteca"))
                .build();

        Launcher launcher = LauncherFactory.create();
        SummaryGeneratingListener resumo = new SummaryGeneratingListener();
        launcher.execute(req, new ArvoreListener(), resumo);

        TestExecutionSummary s = resumo.getSummary();
        System.out.println();
        System.out.println("==================== RESUMO ====================");
        System.out.printf("Testes encontrados : %d%n", s.getTestsFoundCount());
        System.out.printf("Testes aprovados   : %d%n", s.getTestsSucceededCount());
        System.out.printf("Testes com falha   : %d%n", s.getTestsFailedCount());
        System.out.printf("Tempo total (ms)   : %d%n", s.getTimeFinished() - s.getTimeStarted());
        System.out.println("================================================");
        if (s.getTestsFailedCount() > 0) {
            System.out.println();
            System.out.println("Detalhes das falhas:");
            s.printFailuresTo(new PrintWriter(System.out, true), 5);
        }
        System.exit(s.getTotalFailureCount() == 0 ? 0 : 1);
    }

    /** Imprime cada container/teste com indentação proporcional à profundidade. */
    static class ArvoreListener implements TestExecutionListener {
        private TestPlan plano;

        @Override
        public void testPlanExecutionStarted(TestPlan testPlan) {
            this.plano = testPlan;
        }

        @Override
        public void executionStarted(TestIdentifier id) {
            if (id.isContainer() && profundidade(id) > 0) {
                System.out.println(indent(id) + "+ " + id.getDisplayName());
            }
        }

        @Override
        public void executionFinished(TestIdentifier id, TestExecutionResult resultado) {
            if (id.isTest()) {
                String marca = switch (resultado.getStatus()) {
                    case SUCCESSFUL -> "[OK]     ";
                    case FAILED -> "[FALHOU] ";
                    case ABORTED -> "[ABORT]  ";
                };
                System.out.println(indent(id) + marca + id.getDisplayName());
                resultado.getThrowable().ifPresent(t ->
                        System.out.println(indent(id) + "         -> " + t));
            } else if (resultado.getStatus() == TestExecutionResult.Status.FAILED) {
                resultado.getThrowable().ifPresent(t ->
                        System.out.println(indent(id) + "[ERRO no container] " + t));
            }
        }

        private int profundidade(TestIdentifier id) {
            int p = 0;
            var atual = plano.getParent(id);
            while (atual.isPresent()) {
                p++;
                atual = plano.getParent(atual.get());
            }
            return p;
        }

        private String indent(TestIdentifier id) {
            return "  ".repeat(Math.max(0, profundidade(id) - 1));
        }
    }
}
