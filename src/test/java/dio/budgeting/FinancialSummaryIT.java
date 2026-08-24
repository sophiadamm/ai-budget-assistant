package dio.budgeting;

import dio.budgeting.domain.Category;
import dio.budgeting.infrastructure.http.request.TransactionRequest;
import dio.budgeting.infrastructure.http.response.TransactionResponse;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Teste de integração para o endpoint de Resumo Financeiro via IA.
 *
 * Estratégia:
 * 1. Popula o banco diretamente via POST /transactions (JSON, sem IA nem
 * áudio).
 * 2. Chama GET /transactions/summary com o mesmo X-User-Id.
 * 3. Verifica que a IA retornou uma análise com conteúdo.
 *
 * Requer a variável de ambiente OPENAI_API_KEY configurada.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".+")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class FinancialSummaryIT {

        private static final String TEST_USER = "usuario_teste_sophia";

        @LocalServerPort
        private int port;

        private WebTestClient webTestClient() {
                return WebTestClient.bindToServer()
                                .baseUrl("http://localhost:" + port)
                                // o resumo via IA pode demorar mais que o timeout padrão de 5s
                                .responseTimeout(Duration.ofSeconds(30))
                                // aumenta o limite de buffer para suportar respostas de áudio MP3
                                // (padrão é 256KB — insuficiente para o TTS da OpenAI)
                                .codecs(c -> c.defaultCodecs().maxInMemorySize(5 * 1024 * 1024))
                                .build();
        }

        // -----------------------------------------------------------------------
        // Passo 1: Popular o banco via POST /transactions (sem IA, sem áudio)
        // -----------------------------------------------------------------------

        @Test
        @Order(1)
        void should_createTransactions_for_test_user() {
                var transactions = new TransactionRequest[] {
                                new TransactionRequest("Mercado semanal", Category.GROCERIES, 15000),
                                new TransactionRequest("Farmácia vitaminas", Category.PHARMA, 3200),
                                new TransactionRequest("Posto de gasolina", Category.AUTO, 8500),
                                new TransactionRequest("Supermercado mensal", Category.GROCERIES, 45000),
                                new TransactionRequest("Remédio pressão", Category.PHARMA, 1800),
                };

                WebTestClient client = webTestClient();

                for (TransactionRequest tx : transactions) {
                        TransactionResponse body = client.post()
                                        .uri("/transactions")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .header("X-User-Id", TEST_USER)
                                        .bodyValue(tx)
                                        .exchange()
                                        .expectStatus().isCreated()
                                        .expectBody(TransactionResponse.class)
                                        .returnResult()
                                        .getResponseBody();

                        assertThat(body).isNotNull();
                        assertThat(body.id()).isNotBlank();

                        System.out.printf("✅ Transação criada: %s — R$ %.2f%n",
                                        body.description(), body.amount());
                }
        }

        // -----------------------------------------------------------------------
        // Passo 2: Chamar o resumo financeiro via IA e validar a resposta
        // -----------------------------------------------------------------------

        @Test
        @Order(2)
        void should_return_financial_summary_for_test_user() {
                String body = webTestClient().get()
                                .uri("/transactions/summary")
                                .header("X-User-Id", TEST_USER)
                                .exchange()
                                .expectStatus().isOk()
                                .expectBody(String.class)
                                .returnResult()
                                .getResponseBody();

                assertThat(body).isNotBlank();

                // A IA deve mencionar pelo menos uma das categorias ou valores
                assertThat(body).satisfiesAnyOf(
                                b -> assertThat(b).containsIgnoringCase("groceries"),
                                b -> assertThat(b).containsIgnoringCase("mercado"),
                                b -> assertThat(b).containsIgnoringCase("gasto"),
                                b -> assertThat(b).containsIgnoringCase("R$"));

                System.out.println("\n📊 Resumo Financeiro gerado pela IA:");
                System.out.println("=".repeat(60));
                System.out.println(body);
                System.out.println("=".repeat(60));
        }

        // -----------------------------------------------------------------------
        // Passo 3: Chamar o resumo financeiro em áudio e validar a resposta
        // -----------------------------------------------------------------------

        @Test
        @Order(3)
        void should_return_financial_summary_audio_for_test_user() {
                byte[] audioBytes = webTestClient().get()
                                .uri("/transactions/summary/audio")
                                .header("X-User-Id", TEST_USER)
                                .exchange()
                                .expectStatus().isOk()
                                .expectHeader().contentType(MediaType.valueOf("audio/mp3"))
                                .expectBody(byte[].class)
                                .returnResult()
                                .getResponseBody();

                assertThat(audioBytes).isNotNull();
                assertThat(audioBytes.length).isGreaterThan(0);

                System.out.println("\n🎧 Áudio do Resumo Financeiro gerado com sucesso! Tamanho: " + audioBytes.length + " bytes");
        }
}