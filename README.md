# 🤖 AI Budget Assistant

> Projeto final do módulo de Spring AI — Santander Bootcamp 2025 · DIO

Uma API REST inteligente que combina **Spring Boot** e **Spring AI** para registrar e analisar gastos financeiros através de texto, voz e inteligência artificial.

---

## 📌 O que o projeto faz

O AI Budget Assistant permite que você:

- 💾 **Registre transações financeiras** via JSON (REST simples)
- 🎙️ **Envie áudios com comandos de voz** — a IA transcreve, interpreta e salva automaticamente
- 📊 **Receba um resumo financeiro personalizado** gerado por IA, com totais por categoria e dicas de economia
- 🔊 **Ouça o resumo** convertido em áudio (text-to-speech)

### Fluxo principal

```
Áudio do usuário
      │
      ▼
[Whisper - Transcrição]
      │
      ▼
[GPT-4o-mini - Tool Calling]
      │  identifica a intenção e chama as ferramentas certas
      ├──► PersistTransactionUseCase → salva no banco
      └──► ListTransactionsByCategoryUseCase → consulta o banco
      │
      ▼
Resposta em texto
      │
      ▼
[gpt-4o-mini-tts - Text to Speech]
      │
      ▼
Arquivo .mp3 retornado ao cliente
```

---

## ⚙️ Como executar a aplicação

### Pré-requisitos

| Ferramenta | Versão mínima |
|---|---|
| Java | 21 |
| MySQL | 8.x (rodando localmente) |
| OpenAI API Key | — |

### 1. Clone o repositório

```bash
git clone https://github.com/SEU_USUARIO/ai-budget-assistant.git
cd ai-budget-assistant
```

### 2. Configure o banco de dados

Copie o arquivo de exemplo e preencha com suas credenciais do MySQL local:

```bash
cp src/main/resources/application-local.properties.example \
   src/main/resources/application-local.properties
```

Edite `application-local.properties` com suas credenciais:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/budgeting?createDatabaseIfNotExist=true
spring.datasource.username=root
spring.datasource.password=SUA_SENHA_AQUI
```

> 💡 O banco `budgeting` é criado automaticamente na primeira execução graças ao parâmetro `createDatabaseIfNotExist=true`.

### 3. Configure a chave da OpenAI

```bash
export OPENAI_API_KEY="sk-proj-..."
```

> Você pode criar sua chave em: https://platform.openai.com/api-keys

### 4. Suba a aplicação

```bash
./gradlew bootRun
```

A API ficará disponível em: **http://localhost:8080**

Você verá no terminal:
```
Started BudgetingApplication in ~5 seconds
Tomcat started on port 8080
```

---

## 🚀 Como testar o fluxo principal

Use o arquivo [`requests.http`](./requests.http) com o **VS Code REST Client** (extensão `humao.rest-client`) ou o **IntelliJ HTTP Client**.

### Sequência recomendada de testes

#### Passo 1 — Criar transações manualmente

```http
POST http://localhost:8080/transactions
Content-Type: application/json
X-User-Id: joao_silva

{
  "description": "Mercado mensal",
  "amount": 45050,
  "category": "GROCERIES"
}
```

> ℹ️ `amount` é em **centavos**: 45050 = R$ 450,50

#### Passo 2 — Pedir o resumo financeiro via IA

```http
GET http://localhost:8080/transactions/summary
X-User-Id: joao_silva
```

Resposta esperada (gerada pela IA):
```
📊 Resumo dos seus gastos:

• GROCERIES: R$ 450,50
• PHARMA: R$ 32,00

💡 Dica: Seu maior gasto foi no Mercado mensal (R$ 450,50).
Considere planejar uma lista de compras semanal para reduzir
gastos supérfluos no supermercado!
```

#### Passo 3 — Ouvir o resumo em áudio

```bash
curl -H "X-User-Id: joao_silva" \
     http://localhost:8080/transactions/summary/audio \
     --output resumo.mp3 && xdg-open resumo.mp3
```

#### Passo 4 — Enviar um áudio com comando de voz

```bash
curl -X POST http://localhost:8080/transactions/ai \
  -F "file=@src/test/resources/audio/teste_transcricao_01.mp3" \
  -o resposta_ia.mp3 \
  && xdg-open resposta_ia.mp3
```

> A IA transcreve o áudio, entende o comando ("Gastei 50 reais no mercado") e salva a transação automaticamente, retornando uma confirmação em áudio.

---

## 🛠️ Melhoria implementada: Resumo Financeiro com IA

### O que foi adicionado

O projeto base fornecia apenas o endpoint de transcrição de áudio (`/transactions/ai`). A melhoria implementada foi o **endpoint de resumo financeiro** (`/transactions/summary`):

| Endpoint | Método | Descrição |
|---|---|---|
| `GET /transactions/summary` | GET | Resumo em texto gerado por IA |
| `GET /transactions/summary/audio` | GET | Resumo convertido para áudio MP3 |

### Como funciona

1. A API busca todas as transações do usuário identificado pelo header `X-User-Id`
2. Formata a lista de gastos e envia ao **GPT-4o-mini** com um prompt estruturado
3. A IA retorna uma análise com: totais por categoria, maior gasto e uma dica personalizada
4. O endpoint `/summary/audio` converte esse texto em MP3 via **gpt-4o-mini-tts**

### Auditoria por usuário

Cada transação é automaticamente rastreada com:
- `created_by`: identificador do usuário (via header `X-User-Id`)
- `created_at` / `updated_at`: timestamps gerados automaticamente via `@EntityListeners(AuditingEntityListener.class)`

---

## 🏗️ Tecnologias utilizadas

| Tecnologia | Versão | Papel |
|---|---|---|
| Java | 21 | Linguagem principal |
| Spring Boot | 4.1.1 | Framework da aplicação |
| Spring AI | 2.0.0-M4 | Integração com modelos de IA |
| OpenAI Whisper | whisper-1 | Transcrição de áudio para texto |
| OpenAI GPT-4o-mini | — | Chat + Tool Calling |
| OpenAI TTS | gpt-4o-mini-tts | Síntese de voz (text-to-speech) |
| Spring Data JPA | — | Persistência de dados |
| MySQL | 8.x | Banco de dados |
| Lombok | — | Redução de boilerplate |
| Gradle | — | Build tool |

---

## 🗂️ Estrutura do projeto

```
src/main/java/dio/budgeting/
├── domain/                          # Entidades e contratos de repositório
│   ├── Transaction.java             # Entidade de domínio (record)
│   ├── Category.java                # Enum: GROCERIES, PHARMA, AUTO
│   ├── TransactionId.java           # Strong-typed ID
│   └── TransactionRepository.java   # Contrato (interface)
│
├── application/                     # Casos de uso
│   ├── PersistTransactionUseCase    # @Tool: salva transação (usado pela IA)
│   ├── ListTransactionsByCategoryUseCase  # @Tool: consulta por categoria
│   └── FinancialSummaryUseCase      # Gera resumo financeiro com IA
│
└── infrastructure/
    ├── http/                        # Controllers REST
    │   └── TransactionController    # Todos os endpoints da API
    └── persistence/                 # JPA adapters
        ├── entity/TransactionEntity
        └── repository/TransactionEntityRepository
```

---

## ✅ Rodando os testes

### Teste de integração completo (requer `OPENAI_API_KEY`)

O teste `FinancialSummaryIT` executa o fluxo completo end-to-end:

1. Cria 5 transações via `POST /transactions`
2. Chama `GET /transactions/summary` e valida que a IA retornou análise
3. Chama `GET /transactions/summary/audio` e valida que o áudio foi gerado

```bash
export OPENAI_API_KEY="sk-proj-..."
./gradlew test
```

Saída esperada no console:
```
📊 Resumo Financeiro gerado pela IA:
============================================================
• GROCERIES: R$ 600,00 (Mercado semanal + Supermercado mensal)
• PHARMA: R$ 50,00
• AUTO: R$ 85,00
💡 Maior gasto: Supermercado mensal — R$ 450,00
============================================================
🎧 Áudio do Resumo Financeiro gerado com sucesso! Tamanho: 69120 bytes
```

---

## 📚 O que aprendi durante o desafio

- **Spring AI Tool Calling**: como expor casos de uso da aplicação como "ferramentas" que o modelo de linguagem pode invocar automaticamente com `@Tool`
- **Pipeline de áudio completo**: integrar Whisper (STT) + GPT (raciocínio) + TTS em um único endpoint HTTP
- **Arquitetura limpa com IA**: manter a IA isolada na camada de infraestrutura, sem vazar para o domínio — o `ChatClient` age como um orquestrador externo
- **Auditoria JPA**: como rastrear automaticamente quem criou cada registro com `@EnableJpaAuditing` e `@CreatedBy`
- **Montagem de prompts**: a qualidade da resposta da IA depende diretamente de como o prompt é estruturado — iteração e testes são essenciais

---

## 🔗 Referências

- [Spring AI Reference](https://docs.spring.io/spring-ai/reference/index.html)
- [OpenAI API](https://platform.openai.com/docs)
- [DIO Bootcamp](https://www.dio.me/)
