# ggbux

Loja on-line de um único vendedor para itens digitais vendidos por quantidade, com pagamento por Pix.

O comprador escolhe quanto quer, informa e-mail e os usuários para a entrega e paga com o QR Code do Pix. Quando o pagamento é confirmado, o pedido aparece como pago no painel; o vendedor faz a entrega e marca o pedido como entregue. Tudo roda num computador comum com Docker, sem abrir portas no roteador.

## Funcionalidades

**Loja**
- Preço por mil unidades, com quantidade mínima e limite pelo estoque
- Pix pela Stripe, com QR Code, código copia e cola e página de acompanhamento do pedido
- Loja aberta ou fechada pelo painel, com mensagem própria quando fechada
- Não guarda dados do comprador no navegador

**Painel**
- Abrir e fechar a loja, preço, estoque e mensagem de loja fechada
- Lista de pedidos com filtro por status e marcação de entrega
- Resumo de vendas e troca de senha

**Segurança**
- Login com JWT; trocar a senha encerra todas as sessões
- Bloqueio por IP após erros de login e limite de checkouts por minuto
- Webhooks da Stripe com assinatura verificada e reconciliação periódica para pagamentos cujo aviso se perdeu
- Em produção, só as rotas públicas da loja saem pela internet; o painel fica restrito à máquina local

## Tecnologias

| Pasta | Conteúdo |
| --- | --- |
| `backend/` | API em Spring Boot 4 (Java 21), PostgreSQL 16, Flyway, Stripe |
| `frontend/` | Angular, com os projetos `store` (loja) e `admin` (painel) |
| `deploy/` | Docker Compose, Caddy, Cloudflare Tunnel e scripts PowerShell |

## Rodar localmente

Requisitos: Docker, Java 21 e Node 24.

```
docker compose -f deploy/docker-compose.dev.yml up -d
cd backend && ./mvnw spring-boot:run
cd frontend && npm install && npx ng serve store
cd frontend && npx ng serve admin
```

- Loja: http://localhost:4200
- Painel: http://localhost:4201 (usuário `admin`, senha `admin`)
- API: http://localhost:8080

No desenvolvimento o Pix é simulado: depois de criar um pedido, chame `POST /api/dev/orders/{id}/pay` para aprová-lo ou `POST /api/dev/orders/{id}/fail` para recusá-lo.

### Com a Stripe em modo de teste

1. Copie `.envTemplate` para `.env` na raiz e preencha `PAYMENT_GATEWAY=stripe` e `STRIPE_SECRET_KEY` com uma chave `sk_test_`.
2. Com a [Stripe CLI](https://docs.stripe.com/stripe-cli), repasse os webhooks para a API:
   ```
   stripe listen --api-key <STRIPE_SECRET_KEY> --forward-to localhost:8080/api/webhooks/stripe
   ```
3. Coloque o `whsec_...` que ela mostrar em `STRIPE_WEBHOOK_SECRET` e reinicie a API.

No modo de teste o e-mail do comprador decide o resultado: `succeed_immediately@example.com` paga na hora, `expire_immediately@example.com` expira e qualquer outro paga em cerca de 3 minutos.

## Testes

```
cd backend && ./mvnw verify
```

Roda os testes unitários e os de integração. Os de integração usam Testcontainers e precisam do Docker ligado.

## Produção

A produção roda inteira no Docker (`deploy/docker-compose.yml`). A loja é estática e pode ficar em qualquer hospedagem de sites (Cloudflare Pages, Netlify, Vercel...); a API fica no computador do vendedor e é exposta por um Cloudflare Tunnel.

| Serviço | Função |
| --- | --- |
| `db` | PostgreSQL |
| `api` | Spring Boot com o perfil `prod` |
| `caddy` | Proxy: a porta 80 (só o túnel acessa) libera apenas as rotas públicas; o painel fica em http://localhost:8081 |
| `tunnel-quick` | Cloudflare quick tunnel, com URL temporária e sem conta |
| `tunnel` | Cloudflare Tunnel com domínio próprio (`TUNNEL_TOKEN`) |
| `stripe-listen` | Stripe CLI que repassa os webhooks quando a chave é de teste |

Rotas públicas: `/api/store`, `/api/checkout`, `/api/orders/*` e `/api/webhooks/stripe`.

### Configuração

1. Rode `deploy\gerar-senha.ps1`. Ele cria `deploy\prod.env` a partir de `deploy\prod.envTemplate`, gera a senha do banco e o segredo do JWT e pede o usuário e a senha do painel.
2. Preencha no `deploy\prod.env`:
   - `STRIPE_SECRET_KEY`: chave da Stripe
   - `STORE_ORIGIN`: endereço onde a loja está publicada (o CORS só aceita essa origem)
   - `TUNNEL_TOKEN`: só com domínio próprio (Cloudflare Zero Trust → Networks → Tunnels, com hostname público apontando para `http://caddy:80`)
3. Publique o frontend com `npx ng build store` (saída em `frontend/dist/store/browser`). A loja lê o endereço da API em `/config.json`, gerado a partir de `frontend/projects/store/public/config.json`.

O usuário e a senha do painel valem só na primeira subida; depois ficam no banco. Para trocar a senha, use o painel. Para trocar também o usuário, rode `gerar-senha.ps1` de novo.

### Scripts

Em `deploy\`, para PowerShell no Windows:

| Script | Função |
| --- | --- |
| `abrir-loja.ps1` | Sobe os containers e espera a API. Sem domínio próprio, pega a URL do quick tunnel, grava no `config.json` e faz commit e push para a hospedagem publicar a loja de novo |
| `fechar-loja.ps1` | Avisa se há pedidos pagos ou Pix em andamento, fecha a loja, faz backup e desliga os containers |
| `backup.ps1` | Salva o banco em `deploy\backups\` (mantém os 30 mais recentes) |
| `gerar-senha.ps1` | Prepara o `prod.env` ou substitui o usuário do painel |

Com chave de teste (`sk_test_`), o `abrir-loja.ps1` sobe o `stripe-listen` e preenche `STRIPE_WEBHOOK_SECRET` sozinho. Com chave live, cadastre o endpoint `https://<seu-domínio>/api/webhooks/stripe` no painel da Stripe e coloque o segredo dele no `prod.env`.

Sem os scripts, suba com `docker compose --profile quick up -d --build` (quick tunnel) ou `--profile domain` (domínio próprio), dentro de `deploy/`.

### Restaurar um backup

```
cd deploy
docker compose up -d --wait db
docker compose cp backups\<arquivo>.dump db:/tmp/r.dump
docker compose exec db pg_restore -U shop -d shop --clean --if-exists /tmp/r.dump
docker compose up -d
```

### Cuidados

- Nunca rode `docker compose down -v` em `deploy/`: o `-v` apaga o volume do banco.
- O `prod.env` e a pasta `backups` ficam fora do git; guarde cópias dos backups fora da máquina.
- A URL do quick tunnel muda a cada reinício. Para uma loja permanente, use domínio próprio.
- Não divulgue a loja enquanto usar chave de teste: o e-mail `succeed_immediately@example.com` gera pedidos pagos sem dinheiro.
