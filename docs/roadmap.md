# Roadmap

As decisões que orientam estas etapas estão em [decisoes.md](decisoes.md).

## MVP

Cada etapa termina com o CI passando. Os módulos são criados só quando uma etapa precisa deles.

| # | Etapa | Pronto quando |
|---|---|---|
| 1 | **Base do projeto:** Gradle, version catalog, convention plugins, Detekt e CI | O app abre vazio e o CI passa |
| 2 | **Design system:** tema petróleo, `AmountText`, `BalanceCard` e `TransactionItem` | Há previews nos temas claro e escuro |
| 3 | **Base do MVI:** `MviViewModel` | State, Intent e Effect têm testes |
| 4 | **API simulada:** contrato em `docs/api.md`, formato próprio de QR, interceptor e falhas provocadas | O cliente recebe respostas, erros e timeout |
| 5 | **Login e sessão:** token cifrado e renovação | A sessão continua após fechar o app |
| 6 | **Início:** saldo, últimas transações e cache | Os dados aparecem sem internet |
| 7 | **Extrato:** lista, filtro e detalhe | Todos os estados da tela funcionam |
| 8 | **Bloqueio:** biometria ao abrir e ao voltar | O app bloqueia após 30 segundos em segundo plano |
| 9 | **Pagar, parte 1:** leitor de QR, colar código e revisão | Um código válido chega à Revisão |
| 10 | **Pagar, parte 2:** assinatura, idempotência e resultado | O teste de resposta perdida cobra uma única vez |
| 11 | **Cobrar e acabamento:** QR gerado, acessibilidade e README | O projeto está pronto para apresentar |

Se a etapa 10 ficar grande, ela pode ser dividida em dois PRs: pagamento com idempotência e, depois, assinatura com biometria.

## Segunda fase

- Servidor em Ktor com o mesmo contrato da API simulada.
- Pagamento por aproximação com NFC.
- Avaliação da Navigation 3.
