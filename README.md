# ggbux

Loja de um único vendedor. O comprador escolhe a quantidade, paga com Pix (Stripe) e o vendedor entrega no jogo e marca o pedido como entregue no painel.

- `backend/`: API Spring Boot 4 (Java 21) com PostgreSQL 16
- `frontend/`: Angular, projetos `store` (loja pública) e `admin` (painel)
- `deploy/`: Docker e scripts de produção

## Desenvolvimento

Precisa de Docker Desktop, Java 21 e Node 24.

```
docker compose -f deploy/docker-compose.dev.yml up -d
cd backend && ./mvnw spring-boot:run
cd frontend && npx ng serve store
cd frontend && npx ng serve admin
```

Loja em http://localhost:4200, painel em http://localhost:4201 (`admin` / `admin`). No dev o Pix é falso: `POST /api/dev/orders/{id}/pay` marca um pedido como pago.

Testes: `cd backend && ./mvnw verify` (com o Docker ligado).

## Produção

Roda no Docker do PC do vendedor, sem abrir portas: o Cloudflare Tunnel leva as chamadas da loja até a API. A loja fica no Cloudflare Pages e publica a cada push no `master`.

| Serviço | O que faz |
| --- | --- |
| `db` | PostgreSQL, dados no volume `shop_shop-prod-db` |
| `api` | Spring Boot com perfil `prod` |
| `caddy` | Painel em http://localhost:8081 e proxy para a API |
| `tunnel-quick` / `tunnel` | cloudflared com URL temporária ou com domínio próprio |
| `stripe-listen` | Stripe CLI que repassa os webhooks no modo de teste |

Pela internet só passam `/api/store`, `/api/checkout`, `/api/orders/*` e `/api/webhooks/stripe`. O painel só abre no próprio PC.

### Primeira vez

1. Rode `deploy\gerar-senha.ps1`. Ele cria `deploy\prod.env`, gera a senha do banco e o segredo do JWT e pede o usuário e a senha do painel.
2. Cole a chave da Stripe em `STRIPE_SECRET_KEY` no `deploy\prod.env`.
3. Com domínio próprio, preencha `TUNNEL_TOKEN` (Cloudflare Zero Trust → Networks → Tunnels, hostname público apontando para `http://caddy:80`).

O usuário e a senha do painel valem na primeira subida; depois eles moram no banco. Para trocar só a senha, use o painel ("Senha do admin"). Para trocar também o usuário, rode `gerar-senha.ps1` de novo e confirme a substituição: ele grava no `prod.env`, atualiza o banco e encerra as sessões.

### Scripts

Todos em `deploy\`, rodando no PowerShell:

| Script | O que faz |
| --- | --- |
| `abrir-loja.ps1` | Sobe tudo, espera a API e, sem domínio, pega a URL do túnel, grava em `config.json` e dá push para a loja apontar para ela. Abre o painel. |
| `fechar-loja.ps1` | Avisa se há pedido pago ou Pix em andamento, fecha a loja, faz backup e desliga os containers. Os dados ficam no volume. |
| `backup.ps1` | Salva o banco em `deploy\backups\` (mantém os 30 últimos). |
| `gerar-senha.ps1` | Prepara o `prod.env` na primeira vez. |

Com a chave de teste (`sk_test_`), o `abrir-loja.ps1` sobe também o serviço `stripe-listen` (Stripe CLI no Docker), que repassa os webhooks para a API, e grava o segredo dele em `STRIPE_WEBHOOK_SECRET` sozinho. Com a chave live, cadastre o endpoint `https://<domínio>/api/webhooks/stripe` no painel da Stripe e coloque o segredo dele no `prod.env`.

Se um webhook se perder, a API consulta a Stripe a cada 2 minutos e corrige os pedidos pendentes.

### Restaurar um backup

```
cd deploy
docker compose up -d --wait db
docker compose cp backups\<arquivo>.dump db:/tmp/r.dump
docker compose exec db pg_restore -U shop -d shop --clean --if-exists /tmp/r.dump
docker compose up -d
```

### Cuidados

- Nunca rode `docker compose down -v` em `deploy\`: o `-v` apaga o banco de produção.
- Rode o Docker a partir de `C:\Users\...\Documents\...` com D maiúsculo; com `documents` o build recusa o Dockerfile. Os scripts já corrigem isso.
- A URL do quick tunnel muda a cada reinício; o `abrir-loja.ps1` atualiza a loja, mas o Pages leva cerca de um minuto para publicar.
