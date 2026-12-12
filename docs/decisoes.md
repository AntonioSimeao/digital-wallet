# Decisões de arquitetura

## 1. Escopo do MVP

**Data:** 2026-12-12

**Escolha:** conta com saldo e pagamento por QR Code, em um fluxo inspirado no Pix.

| Fluxo | Telas |
|---|---|
| Acesso | Login e desbloqueio por biometria |
| Início | Saldo, atalhos e últimas transações |
| Extrato | Lista com filtro e detalhe da transação |
| Pagar | Leitor de QR, revisão, confirmação e comprovante |
| Cobrar | Valor e QR gerado |

**Motivo:** o fluxo traz problemas reais de pagamentos, como evitar cobrança duplicada com idempotência, lidar com queda de rede durante a operação, tratar pagamentos pendentes e autenticar antes de confirmar.

**Descartado:**

- **Conta essencial, só com extrato e transferência:** mostra pouco do domínio de pagamentos.
- **Carteira de cartões com NFC e HCE:** um pagamento real exige bandeira, emissor e certificação, e a demonstração depende de aparelho físico e leitor.

**Fora do MVP:** cadastro de conta, cartões, NFC, notificações e transferência por contato. NFC pode entrar em uma segunda fase.

## 2. Arquitetura

### 2.1 Módulos e camadas

**Data:** 2026-12-12

**Escolha:** Clean Architecture com a apresentação dividida por funcionalidade e o código compartilhado em `core`.

| Módulo | Responsabilidade |
|---|---|
| `:app` | `MainActivity`, navegação entre features e inicialização do Koin |
| `:feature:auth`, `:feature:home`, `:feature:statement`, `:feature:pay`, `:feature:charge` | Telas e ViewModels de cada fluxo |
| `:core:domain` | Modelos, casos de uso e interfaces de repositório, em Kotlin puro |
| `:core:data` | Implementação dos repositórios |
| `:core:network` | Comunicação com a API |
| `:core:security` | Armazenamento seguro e biometria |
| `:core:presentation` | Classe base do MVI |
| `:core:designsystem` | Tema e componentes visuais |
| `:core:testing` | Utilitários de teste |

**Regras de dependência:**

- Uma feature nunca depende de outra.
- `:core:domain` não depende de nenhum outro módulo nem do Android.
- `:core:data` implementa as interfaces definidas em `:core:domain`.
- A configuração comum do Gradle fica em convention plugins.

**Motivo:** saldo e transações são usados por quase todos os fluxos, então um domínio único evita duplicação. A separação por feature isola as telas e aproveita melhor o cache do build.

**Descartado:**

- **Módulos apenas por camada:** misturam todas as funcionalidades e não impedem que uma use classes da outra.
- **Funcionalidade e camada em módulos separados:** geram mais de 15 módulos para cinco fluxos. Passam a valer a pena com mais times ou domínios independentes.

### 2.2 MVI e fluxo de estado

**Data:** 2026-12-12

**Escolha:** classe base própria e pequena, `MviViewModel<State, Intent, Effect>`, em `:core:presentation`.

- **Intent:** ação da pessoa na tela.
- **State:** objeto imutável com tudo o que a tela precisa para se desenhar, exposto em `StateFlow`.
- **Effect:** evento de uma única vez, como navegar ou abrir a biometria.

**Regras:**

- A tela só envia intents e desenha o estado recebido.
- Estados que se excluem são modelados com `sealed interface`.
- O resultado de um pagamento fica no State, nunca no Effect, porque um effect pode se perder quando a tela é recriada ou o app vai para segundo plano.

**Motivo:** padroniza as telas sem repetir estrutura e sem esconder o funcionamento do fluxo de estado.

**Descartado:**

- **MVI por convenção, sem classe base:** repete a mesma estrutura em cada ViewModel e abre espaço para padrões diferentes.
- **Biblioteca pronta, como Orbit ou MVIKotlin:** adiciona uma dependência para algo que cabe em poucas linhas.

## 3. Dados e backend

### 3.1 API

**Data:** 2026-12-12

**Escolha:** API simulada no MVP e servidor em Ktor em uma segunda fase, com o mesmo contrato.

- A simulação acontece na camada HTTP, com um interceptor do OkHttp que mantém saldo e transações em memória.
- O contrato da API fica documentado para ser implementado depois no Ktor.
- Cada pagamento leva uma chave de idempotência, reutilizada em novas tentativas.
- A simulação permite provocar timeout, saldo insuficiente e pagamento pendente.

**Motivo:** o projeto roda sem configuração, e Retrofit, Moshi, timeout e tratamento de erros são exercitados de verdade. O MVP concentra o esforço no app.

**Descartado:**

- **Apenas API simulada:** não deixa previsto um servidor real.
- **Ktor desde o início:** é quase um segundo projeto e exige subir ou hospedar o servidor para avaliar o app.

### 3.2 Armazenamento local

**Data:** 2026-12-12

**Escolha:** Room como cache de leitura para saldo e extrato, dentro de `:core:data`.

- A API é a fonte da verdade, e o cache guarda a última resposta recebida.
- Sem internet, o app mostra os dados salvos.
- Pagamentos exigem conexão e nunca ficam em fila para envio posterior.

**Motivo:** a pessoa consulta saldo e extrato mesmo sem internet, sem o risco de um pagamento ser feito com saldo desatualizado.

**Descartado:**

- **Sem armazenamento local:** deixa o app vazio quando não há internet.
- **Offline completo, com fila de pagamentos:** um pagamento poderia ser executado muito depois da intenção da pessoa e com outro saldo.

### 3.3 Formato do QR Code

**Data:** 2026-12-12

**Escolha:** formato próprio, inspirado no Pix.

**Motivo:** é mais simples de gerar, ler e testar, e o app não parece uma cópia do padrão oficial.

**Descartado:**

- **Padrão oficial do Pix:** traz complexidade que não agrega a uma demonstração sem integração real.

## 4. Segurança

### 4.1 Armazenamento do token

**Data:** 2026-12-12

**Escolha:** refresh token cifrado com AES-GCM, usando uma chave do Android Keystore, e salvo no DataStore.

**Regras:**

- O access token fica apenas em memória.
- Se a chave for perdida, o app pede login novamente.
- Token e cache ficam fora do backup do Android e são apagados ao sair da conta.
- Tokens e dados pessoais nunca aparecem em logs, inclusive nos do OkHttp.
- O banco do Room não tem cifra adicional no MVP, porque não guarda credenciais e já conta com o isolamento entre apps e a criptografia de armazenamento do Android.

**Motivo:** usa APIs atuais, integra bem com coroutines e Flow e exige pouco código de criptografia.

**Descartado:**

- **EncryptedSharedPreferences:** a biblioteca foi descontinuada.
- **DataStore com Tink:** adiciona uma dependência para um uso pequeno. Deve ser reavaliado em um produto real, por reduzir o risco de erro.

### 4.2 Biometria

**Data:** 2026-12-12

**Escolha:** autenticação simples para abrir o app e autenticação com chave do Keystore para pagar.

- Ao confirmar um pagamento, a autenticação libera uma chave que assina valor, recebedor e chave de idempotência.
- A chave pública é cadastrada no login, e a API verifica a assinatura.

**Regras:**

- PIN, padrão ou senha do aparelho servem de alternativa à biometria.
- `minSdk` 30, para liberar a chave tanto com biometria quanto com o bloqueio do aparelho sem um caminho separado para versões antigas.
- Sem bloqueio de tela configurado, o app não paga e orienta a pessoa a ativá-lo.
- O app bloqueia novamente depois de 30 segundos em segundo plano.
- Se a chave for invalidada, o app pede login e cadastra outra.

**Motivo:** a proteção mais forte fica onde o dinheiro se move. A assinatura prova a autorização e deixa de valer se os dados do pagamento forem alterados.

**Descartado:**

- **Autenticação simples nos dois momentos:** o servidor não recebe nenhuma prova de que a pessoa autorizou o pagamento.
- **Autenticação com chave nos dois momentos:** a renovação do refresh token poderia exigir novas autenticações durante a sessão.

### 4.3 Bloqueio do app

**Data:** 2026-12-12

**Escolha:** o app bloqueia após 30 segundos em segundo plano e pede biometria para voltar.

**Motivo:** permite uma troca rápida de app sem nova autenticação, e o comportamento é simples de explicar e de testar.

## 5. Design e fluxo de telas

### 5.1 Identidade visual

**Data:** 2026-12-12

**Escolha:** Material 3 com tema próprio e componentes do domínio em `:core:designsystem`, como `BalanceCard`, `TransactionItem` e `AmountText`.

**Regras:**

- Temas claro e escuro desde o início, sem cores dinâmicas.
- Cor nunca é o único sinal: entrada e saída de dinheiro também têm sinal, ícone ou texto.
- Valores são guardados em centavos, como `Long`, e formatados em reais pelo `AmountText`.
- O saldo pode ser ocultado com um toque.
- Toda tela tem preview dos estados carregando, com dados, vazio e erro.

**Motivo:** cria uma identidade reconhecível com esforço moderado e mantém a acessibilidade dos componentes do Material.

**Descartado:**

- **Material 3 padrão com cores dinâmicas:** deixa o app sem identidade e com aparência diferente em cada aparelho.
- **Design system do zero:** exige refazer acessibilidade, foco e estados de toque, e desvia o projeto de pagamentos.

**Paleta:** petróleo.

| Cor | Tema claro | Tema escuro |
|---|---|---|
| Principal | `#0B5E63` | `#7FD4D6` |
| Texto sobre a principal | `#FFFFFF` | `#003739` |
| Fundo | `#F6FAF9` | `#0E1515` |
| Texto sobre o fundo | `#171D1D` | `#DDE4E3` |

A cor principal tem contraste acima de 7:1 com o texto do botão e com o fundo, nos dois temas. Foram descartadas a paleta índigo, por ser comum em bancos, e a terracota, por ficar próxima do vermelho associado a erro.

### 5.2 Navegação e fluxo de telas

**Data:** 2026-12-12

**Escolha:** Navigation Compose com rotas tipadas, concentrada em `:app`.

```
Login ──► Início
            ├── Extrato ──► Detalhe da transação
            ├── Pagar ──► Leitor de QR ──► Revisão ──► (biometria) ──► Resultado
            └── Cobrar ──► Valor ──► QR gerado

Bloqueio: aparece por cima de qualquer tela ao abrir ou voltar para o app
```

**Regras:**

- As features não se conhecem: cada uma avisa o que aconteceu, e `:app` decide o destino.
- O Início é o centro do app, com atalhos e sem barra inferior.
- O Resultado é uma única tela, com os estados processando, aprovado, pendente e recusado. Quando aprovado, mostra o comprovante.
- Depois de confirmar um pagamento, voltar leva ao Início, nunca à Revisão.
- O leitor de QR também aceita colar o código, para quem nega a permissão da câmera.

**Motivo:** é uma biblioteca madura, com argumentos conferidos na compilação. Concentrar a navegação em `:app` reduz o impacto de uma troca futura.

**Descartado:**

- **Navigation 3:** é recente e tem menos exemplos. Pode ser reavaliada depois do MVP.
- **Navegação própria:** exige refazer botão voltar, restauração de estado e ciclo de vida dos ViewModels.

## 6. Qualidade

**Data:** 2026-12-12

**Escolha:** verificação equilibrada, com foco no fluxo de pagamento.

- Testes unitários dos casos de uso e ViewModels.
- Testes da camada de dados com a API simulada, cobrindo timeout, nova tentativa e idempotência.
- Testes de tela em Compose apenas no fluxo de pagar, na JVM com Robolectric.
- Detekt com as regras do ktlint.

**Em cada pull request, o GitHub Actions executa:** Detekt, Android Lint, testes e build de debug.

**Regras:**

- Fakes em vez de mocks.
- Turbine para testar Flow.
- Nomes de teste descrevem o comportamento.
- O CI entra na primeira etapa da implementação.

**Motivo:** concentra o esforço onde um erro custa dinheiro. O cenário principal é o pagamento processado cuja resposta se perde: o app tenta de novo, e o saldo diminui uma única vez.

**Descartado:**

- **Verificação essencial, só com testes unitários:** não cobre as telas nem a comunicação com a API.
- **Verificação completa, com screenshots, cobertura mínima e emulador no CI:** deixa o CI lento e aumenta a manutenção.

## 7. Build

**Data:** 2026-12-12

**Escolha:** versões no version catalog, configuração comum em convention plugins no `build-logic` e Detekt 2.0.0-alpha.8.

- `applicationId`: `com.antoniosimeao.digitalwallet`.
- `minSdk` 30, `targetSdk` 37 e `compileSdk` 37.2, exigido pela versão atual do Compose.
- O Detekt é aplicado uma vez, na raiz, e analisa todos os arquivos Kotlin, inclusive os novos módulos e o `build-logic`.
- A versão alpha do Detekt fica fixada no catálogo e é trocada pela estável quando ela sair.

**Motivo:** cada configuração fica em um só lugar, e o Detekt 2 acompanha as versões atuais do Android Gradle Plugin e do Kotlin.

**Descartado:**

- **Detekt 1.23.8:** é a última estável, mas é anterior ao Android Gradle Plugin 9.
- **Detekt aplicado módulo a módulo:** um módulo novo poderia ficar sem análise por esquecimento.
