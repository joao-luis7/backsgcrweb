# backsgcrweb

**SGCR Web Back-End — Sistema de Gestão de Contas a Receber**

Back-end em **Java + Spring Boot** do **SGCR (Sistema de Gestão de Contas a Receber)**, uma API REST financeira e de vendas voltada para o varejo. Este repositório nasceu da refatoração do projeto legado desktop (`prg03projetosgcr` em Java Swing) para uma **API REST**, desacoplando a camada visual para atender o front-end Web SPA em React ([`prg04sgcrweb`](https://github.com/joao-luis7/prg04sgcrweb)) e clientes HTTP.

## Arquitetura e Decisões Técnicas

- **API REST desacoplada:** Camada visual desktop removida e substituída por controladores REST (`@RestController`) com contratos em JSON, paginação Spring Data (`Pageable`) e códigos de status HTTP padronizados.
- **Arquitetura em Camadas (*Package by Feature*):** Organização por domínio (`Controller` -> `Service` -> `Repository` -> `PostgreSQL`), utilizando DTOs dedicados na fronteira da API e entidades JPA isoladas na camada de persistência.
- **Segurança e Controle de Acesso (JWT):** Autenticação stateless via **Spring Security + JWT (`jjwt`)**, autorização por perfil (`ADMIN` e `CAIXA`), proteção anti-lockout na gestão de funcionários e endpoints de relatórios restritos a administradores (`ROLE_ADMIN`).
- **Precisão Monetária:** Cálculos financeiros, entidades JPA e DTOs padronizados em **`BigDecimal`** com escala monetária consistente para vendas, estornos, saldo devedor, amortização FIFO e relatórios.
- **Validação e Exceções:** Validação *fail-fast* com Jakarta Bean Validation e tratamento centralizado de erros sem exposição de *stack trace* nas respostas HTTP.

## Módulos de Domínio

O código-fonte reside em `src/main/java/br/com/ifba/prg03projetosgcr/` e é organizado por funcionalidade:

- **`categoria/`** — Agrupamento e gerenciamento lógico de categorias de produtos.
- **`produto/`** — Catálogo de itens, controle de estoque e alerta de estoque crítico (`<= 5` unidades).
- **`cliente/`** — Cadastro de clientes, endereço (`Endereco`), limite de crédito opcional e controle de `saldoDevedor`.
- **`venda/`** — Registro de vendas (`Venda`, `ItemVenda`, `StatusVenda`) nas modalidades à vista (`DINHEIRO`, `CARTAO`, `PIX`) e a prazo (`FIADO`), com baixa de estoque e cancelamento/estorno transacional.
- **`pagamento/`** — Recebimento de contas (`Pagamento`, `FormaPagamento`) com abatimento no `saldoDevedor` e amortização FIFO (das vendas em `FIADO` mais antigas para as mais recentes).
- **`lembrete/`** — Identificação de clientes elegíveis e gerenciamento de lembretes de cobrança/vencimento (`Lembrete`, `StatusLembrete`).
- **`relatorio/`** — Relatórios analíticos por período (`GET /relatorios/resumo`, `/produtos-mais-vendidos` e `/inadimplentes` com apuração FIFO para atrasos `> 30 dias`), restritos a `ROLE_ADMIN`.
- **`dashboard/`** — Consultas analíticas de faturamento, vendas do dia, clientes ativos e inadimplência.
- **`funcionario/`** — Autenticação JWT, cadastro e controle de acesso por perfil (`PerfilAcesso`: `ADMIN`, `CAIXA`), com proteção anti-lockout.
- **Pacotes transversais:** `core/` (`Transacao`), `infrastructure/` (`PersistenceEntity`, `RegraNegocioException` e manipuladores globais), `config/`, `util/` (`ValidatorUtil`, `CampoPesquisaUtil`) e `client/` (`SpringClient`).

## Stack Tecnológica

- **Linguagem:** Java 21
- **Framework:** Spring Boot 4.0.6 (`Web`, `Data JPA`, `Security`, `Validation`, `WebFlux`)
- **Autenticação:** JWT (`io.jsonwebtoken:jjwt` 0.12.6)
- **Banco de Dados:** PostgreSQL (Neon)
- **Mapeamento e Utilitários:** ModelMapper 3.2.1, Lombok, SLF4J
- **Build e Testes:** Maven Wrapper (`mvnw` / `mvnw.cmd`), JUnit / Spring Test e collections Postman em `postman/`

## Como Executar Localmente

1. Crie o arquivo `.env.properties` na raiz do projeto (ignorado pelo Git) com as variáveis de banco de dados e JWT:

```properties
DB_URL=jdbc:postgresql://<host>/<database>?sslmode=require
DB_USERNAME=<usuario>
DB_PASSWORD=<senha>
JWT_SECRET=<chave-secreta-jwt>
JWT_EXPIRATION_MS=28800000
```

2. Compile, execute os testes ou inicie a aplicação usando o Maven Wrapper:

```bash
./mvnw clean compile
./mvnw test
./mvnw spring-boot:run
```

No Windows (PowerShell/CMD), utilize `mvnw.cmd` no lugar de `./mvnw`.
