# Ateliê Roots

Aplicativo Android de vendas de peças de crochê artesanal. A cliente navega por um catálogo com filtros, monta uma sacola de compras salva no celular e finaliza o pedido pelo WhatsApp da artesã, com os itens e o total já preenchidos.

Projeto da disciplina **Programação para Dispositivos Móveis (Android/Kotlin)**, IFPA Campus Belém.
Dupla: **Ana Clara de Carvalho** e **Samuel Costa da Cunha**.

## Telas (6 Activities)

| Activity | O que faz |
|---|---|
| `MainActivity` | Login, conferindo a conta no SQLite |
| `CadastroActivity` | Cadastro da cliente, com validações |
| `HomeActivity` | Boas-vindas com o nome recebido por `putExtra` |
| `CatalogoActivity` | Catálogo em grade (RecyclerView), filtro por categoria (Spinner) e tamanho (Chips) |
| `ProdutoActivity` | Detalhe da peça, recebida pelo id via `putExtra` |
| `SacolaActivity` | Sacola de compras com CRUD completo e finalização do pedido |

## Persistência (SQLite)

`DatabaseHelper` (SQLiteOpenHelper) com as tabelas `usuarios`, `produtos` e `sacola`.
A sacola tem o CRUD completo: adicionar, listar, alterar quantidade e tamanho, e remover (com AlertDialog de confirmação). Os dados continuam salvos depois de fechar e reabrir o app.

## Intents implícitas

- **Compartilhar** a peça (`ACTION_SEND`)
- **Falar com a artesã** pelo discador (`ACTION_DIAL`)
- **Finalizar pedido** no WhatsApp (`ACTION_VIEW` com link `wa.me`)

## Como rodar

1. Abra a pasta do projeto no Android Studio (a que contém `settings.gradle.kts`).
2. Espere o Gradle sincronizar.
3. Rode no emulador ou no celular e crie uma conta em "Cadastre-se".
