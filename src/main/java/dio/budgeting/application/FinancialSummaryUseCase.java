package dio.budgeting.application;

import dio.budgeting.infrastructure.persistence.entity.TransactionEntity;
import dio.budgeting.infrastructure.persistence.repository.TransactionEntityRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FinancialSummaryUseCase {

    private final TransactionEntityRepository repository;
    private final ChatClient chatClient;

    public FinancialSummaryUseCase(TransactionEntityRepository repository,
                                   ChatClient.Builder chatClientBuilder) {
        this.repository = repository;
        this.chatClient = chatClientBuilder
                .defaultSystem("Você é um consultor financeiro pessoal. Responda sempre em português brasileiro.")
                .build();
    }

    public String execute(String userId) {
        List<TransactionEntity> transactions = repository.findAllByCreatedBy(userId);

        if (transactions.isEmpty()) {
            return "Nenhuma transação encontrada para o usuário '%s'.".formatted(userId);
        }

        // Formata a lista de gastos como texto para enviar à IA
        String listaDeGastos = transactions.stream()
                .map(t -> "- %s: R$ %.2f (categoria: %s, em: %s)".formatted(
                        t.getDescription(),
                        t.getAmount() / 100.0,
                        t.getCategory().name(),
                        t.getCreatedAt().toLocalDate()))
                .collect(Collectors.joining("\n"));

        String prompt = """
                Analise os gastos abaixo e me forneça:
                1. Um resumo dos totais gastos por categoria (em R$).
                2. Uma observação sobre o maior gasto individual.
                3. Uma dica prática e amigável de como eu poderia economizar com base nesse perfil de gastos.

                Meus gastos:
                %s
                """.formatted(listaDeGastos);

        return chatClient.prompt()
                .user(prompt)
                .call()
                .content();
    }
}
