# FinanSEI

**Smart Expense Insights**

API REST para controlar suas finanças pessoais. Registre receitas e gastos, veja resumos mensais e exporte seus dados.

Com IA, basta escrever "gastei 45 reais no mercado ontem" e confirmar o lançamento.

> Projeto em desenvolvimento.

## Como rodar

Você precisa do Java 21 e do Docker. O Maven já vem no projeto (`mvnw`).

1. Copie `.env.example` para `.env` e preencha `JWT_SEGREDO` com um texto aleatório de pelo menos 32 caracteres. Para gerar um: `openssl rand -base64 48`.
2. Suba o banco: `docker compose up -d --wait`
3. Suba a API: `./mvnw spring-boot:run` (no Windows, `.\mvnw.cmd spring-boot:run`)

A API fica em `http://localhost:8080`, e a documentação, em `http://localhost:8080/swagger-ui.html`. As tabelas são criadas pelo Flyway na primeira execução.

Para testar pelo Swagger, cadastre um usuário, faça login, copie o `token` da resposta e cole em **Authorize**.

## Rotas

| Método | Rota | O que faz | Precisa de token |
|---|---|---|---|
| POST | `/auth/cadastro` | Cadastra um usuário | Não |
| POST | `/auth/login` | Devolve um token JWT | Não |

Qualquer outra rota responde 401 sem um token válido no cabeçalho `Authorization: Bearer <token>`.

Os erros têm sempre o mesmo formato ([RFC 9457](https://www.rfc-editor.org/rfc/rfc9457)). Erros de validação também trazem a lista `campos`:

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Há campos inválidos na requisição.",
  "campos": [{ "campo": "senha", "mensagem": "A senha precisa ter pelo menos 8 caracteres." }]
}
```

## Testes

`./mvnw test`, com o Docker ligado. Os testes sobem um PostgreSQL temporário e não usam o seu banco local.

## Configuração

| Variável | Para que serve |
|---|---|
| `BANCO_URL` | Endereço JDBC do PostgreSQL |
| `BANCO_USUARIO`, `BANCO_SENHA` | Acesso ao banco |
| `JWT_SEGREDO` | Chave que assina os tokens, com pelo menos 32 caracteres |
| `JWT_VALIDADE` | Validade do token (padrão: `1h`) |

### Usando o Supabase

No painel do Supabase, abra **Connect**, escolha **Session pooler** e copie os dados para as variáveis:

```
BANCO_URL=jdbc:postgresql://<host do pooler>:5432/postgres?sslmode=require
BANCO_USUARIO=postgres.<id do projeto>
BANCO_SENHA=<senha do banco>
```

A conexão direta do plano gratuito só funciona em redes com IPv6; o pooler funciona em IPv4.
