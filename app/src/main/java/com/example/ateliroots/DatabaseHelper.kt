package com.example.ateliroots

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Banco de dados SQLite do app (SQLiteOpenHelper nativo, sem Room).
 * O arquivo "ateliroots.db" fica salvo no celular, então os dados continuam
 * lá depois de fechar e abrir o app.
 *
 * IMPORTANTE: os métodos daqui acessam o disco. As telas chamam eles
 * fora da thread principal (lifecycleScope + Dispatchers.IO).
 */
class DatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context, NOME_BANCO, null, VERSAO_BANCO) {

    companion object {
        private const val NOME_BANCO = "ateliroots.db"

        // Versão 1: produtos + usuarios
        // Versão 2: nova tabela "sacola" e tamanhos disponíveis por produto
        private const val VERSAO_BANCO = 2

        // Tabela de produtos
        const val TABELA_PRODUTOS = "produtos"
        const val COL_ID = "id"
        const val COL_NOME = "nome"
        const val COL_CATEGORIA = "categoria"
        const val COL_TAMANHO = "tamanho" // em produtos: tamanhos disponíveis, ex.: "P,M,G"
        const val COL_PRECO = "preco"
        const val COL_DESCRICAO = "descricao"

        // Tabela de usuários
        const val TABELA_USUARIOS = "usuarios"
        const val COL_EMAIL = "email"
        const val COL_CEP = "cep"
        const val COL_SENHA = "senha"

        // Tabela da sacola (itens que cada cliente quer comprar)
        const val TABELA_SACOLA = "sacola"
        const val COL_USUARIO_EMAIL = "usuario_email"
        const val COL_PRODUTO_ID = "produto_id"
        const val COL_QUANTIDADE = "quantidade" // em sacola: tamanho escolhido fica em COL_TAMANHO

        const val QUANTIDADE_MAXIMA = 99

        // Uma única instância para o app inteiro (evita abrir o banco várias vezes)
        @Volatile
        private var instancia: DatabaseHelper? = null

        fun getInstance(context: Context): DatabaseHelper =
            instancia ?: synchronized(this) {
                instancia ?: DatabaseHelper(context.applicationContext).also { instancia = it }
            }
    }

    // Chamado só na primeira vez que o banco é criado
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABELA_PRODUTOS (" +
                    "$COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COL_NOME TEXT NOT NULL, " +
                    "$COL_CATEGORIA TEXT NOT NULL, " +
                    "$COL_TAMANHO TEXT NOT NULL, " +
                    "$COL_PRECO REAL NOT NULL, " +
                    "$COL_DESCRICAO TEXT)"
        )

        db.execSQL(
            "CREATE TABLE $TABELA_USUARIOS (" +
                    "$COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COL_NOME TEXT NOT NULL, " +
                    "$COL_EMAIL TEXT NOT NULL UNIQUE, " +
                    "$COL_CEP TEXT, " +
                    "$COL_SENHA TEXT NOT NULL)"
        )

        criarTabelaSacola(db)

        // Produtos de exemplo (mesmos nomes, preços e categorias de antes)
        inserirProduto(db, Produto(nome = "Blusa Mermaid", categoria = "Blusas", tamanhos = "P,M,G",
            preco = 119.90, descricao = "Blusa 100% algodão feita à mão"))
        inserirProduto(db, Produto(nome = "Bolsa Granny Square", categoria = "Bolsas", tamanhos = "Único",
            preco = 145.00, descricao = "Bolsa artesanal em crochê granny square"))
        inserirProduto(db, Produto(nome = "Saia Lily", categoria = "Saias", tamanhos = "P,M",
            preco = 120.50, descricao = "Saia em crochê feita à mão"))
    }

    // Tabela da sacola. UNIQUE impede duas linhas do mesmo produto/tamanho para o mesmo cliente.
    private fun criarTabelaSacola(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS $TABELA_SACOLA (" +
                    "$COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COL_USUARIO_EMAIL TEXT NOT NULL, " +
                    "$COL_PRODUTO_ID INTEGER NOT NULL, " +
                    "$COL_TAMANHO TEXT NOT NULL, " +
                    "$COL_QUANTIDADE INTEGER NOT NULL, " +
                    "UNIQUE($COL_USUARIO_EMAIL, $COL_PRODUTO_ID, $COL_TAMANHO))"
        )
    }

    /**
     * Chamado quando quem já tinha o app instalado recebe uma versão nova do banco.
     * Não apaga nada: só acrescenta o que mudou (os usuários cadastrados continuam).
     */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            criarTabelaSacola(db)
            // Na versão 1 cada produto tinha um tamanho só; agora guardamos os disponíveis
            db.execSQL("UPDATE $TABELA_PRODUTOS SET $COL_TAMANHO = 'P,M,G' WHERE $COL_NOME = 'Blusa Mermaid'")
            db.execSQL("UPDATE $TABELA_PRODUTOS SET $COL_TAMANHO = 'Único' WHERE $COL_NOME = 'Bolsa Granny Square'")
            db.execSQL("UPDATE $TABELA_PRODUTOS SET $COL_TAMANHO = 'P,M' WHERE $COL_NOME = 'Saia Lily'")
        }
    }

    // ===================== PRODUTOS (somente leitura para o cliente) =====================

    private fun inserirProduto(db: SQLiteDatabase, p: Produto): Long {
        val valores = ContentValues()
        valores.put(COL_NOME, p.nome)
        valores.put(COL_CATEGORIA, p.categoria)
        valores.put(COL_TAMANHO, p.tamanhos)
        valores.put(COL_PRECO, p.preco)
        valores.put(COL_DESCRICAO, p.descricao)
        return db.insert(TABELA_PRODUTOS, null, valores)
    }

    // Lista os produtos. Se a categoria for "Todas", não filtra.
    fun listarProdutos(categoria: String = "Todas"): List<Produto> {
        val lista = mutableListOf<Produto>()
        val cursor = if (categoria == "Todas") {
            readableDatabase.query(TABELA_PRODUTOS, null, null, null, null, null, "$COL_NOME ASC")
        } else {
            readableDatabase.query(TABELA_PRODUTOS, null, "$COL_CATEGORIA = ?",
                arrayOf(categoria), null, null, "$COL_NOME ASC")
        }
        cursor.use {
            while (it.moveToNext()) lista.add(cursorParaProduto(it))
        }
        return lista
    }

    // Busca um produto pelo id (ou null se não existir)
    fun buscarProdutoPorId(id: Long): Produto? {
        readableDatabase.query(TABELA_PRODUTOS, null, "$COL_ID = ?",
            arrayOf(id.toString()), null, null, null).use {
            return if (it.moveToFirst()) cursorParaProduto(it) else null
        }
    }

    private fun cursorParaProduto(c: Cursor): Produto = Produto(
        id = c.getLong(c.getColumnIndexOrThrow(COL_ID)),
        nome = c.getString(c.getColumnIndexOrThrow(COL_NOME)),
        categoria = c.getString(c.getColumnIndexOrThrow(COL_CATEGORIA)),
        tamanhos = c.getString(c.getColumnIndexOrThrow(COL_TAMANHO)),
        preco = c.getDouble(c.getColumnIndexOrThrow(COL_PRECO)),
        descricao = c.getString(c.getColumnIndexOrThrow(COL_DESCRICAO)) ?: ""
    )

    // ===================== SACOLA (CRUD do cliente) =====================

    /**
     * CREATE: adiciona um produto na sacola.
     * Se já existir o mesmo produto com o mesmo tamanho, soma a quantidade (UPDATE).
     */
    fun adicionarNaSacola(email: String, produtoId: Long, tamanho: String, quantidade: Int): Boolean {
        val db = writableDatabase
        db.beginTransaction() // tudo ou nada
        try {
            val existente = buscarLinhaSacola(db, email, produtoId, tamanho)
            if (existente != null) {
                val (idLinha, qtdAtual) = existente
                val novaQtd = (qtdAtual + quantidade).coerceAtMost(QUANTIDADE_MAXIMA)
                val valores = ContentValues()
                valores.put(COL_QUANTIDADE, novaQtd)
                db.update(TABELA_SACOLA, valores, "$COL_ID = ?", arrayOf(idLinha.toString()))
            } else {
                val valores = ContentValues()
                valores.put(COL_USUARIO_EMAIL, email)
                valores.put(COL_PRODUTO_ID, produtoId)
                valores.put(COL_TAMANHO, tamanho)
                valores.put(COL_QUANTIDADE, quantidade.coerceIn(1, QUANTIDADE_MAXIMA))
                if (db.insert(TABELA_SACOLA, null, valores) == -1L) return false
            }
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    // Procura a linha (id, quantidade) de um produto/tamanho na sacola do cliente
    private fun buscarLinhaSacola(db: SQLiteDatabase, email: String, produtoId: Long, tamanho: String): Pair<Long, Int>? {
        db.query(TABELA_SACOLA, arrayOf(COL_ID, COL_QUANTIDADE),
            "$COL_USUARIO_EMAIL = ? AND $COL_PRODUTO_ID = ? AND $COL_TAMANHO = ?",
            arrayOf(email, produtoId.toString(), tamanho), null, null, null).use {
            return if (it.moveToFirst()) Pair(it.getLong(0), it.getInt(1)) else null
        }
    }

    // READ: lista a sacola do cliente, juntando (JOIN) com os dados do produto
    fun listarSacola(email: String): List<ItemSacola> {
        val sql = "SELECT s.$COL_ID, s.$COL_PRODUTO_ID, s.$COL_TAMANHO, s.$COL_QUANTIDADE, " +
                "p.$COL_NOME, p.$COL_CATEGORIA, p.$COL_TAMANHO, p.$COL_PRECO " +
                "FROM $TABELA_SACOLA s JOIN $TABELA_PRODUTOS p ON p.$COL_ID = s.$COL_PRODUTO_ID " +
                "WHERE s.$COL_USUARIO_EMAIL = ? ORDER BY s.$COL_ID ASC"
        val lista = mutableListOf<ItemSacola>()
        readableDatabase.rawQuery(sql, arrayOf(email)).use {
            while (it.moveToNext()) {
                lista.add(ItemSacola(
                    id = it.getLong(0),
                    produtoId = it.getLong(1),
                    tamanho = it.getString(2),
                    quantidade = it.getInt(3),
                    nome = it.getString(4),
                    categoria = it.getString(5),
                    tamanhosDisponiveis = it.getString(6),
                    precoUnitario = it.getDouble(7)
                ))
            }
        }
        return lista
    }

    // Soma das quantidades (número do contador da toolbar)
    fun contarItensSacola(email: String): Int {
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM($COL_QUANTIDADE), 0) FROM $TABELA_SACOLA WHERE $COL_USUARIO_EMAIL = ?",
            arrayOf(email)).use {
            return if (it.moveToFirst()) it.getInt(0) else 0
        }
    }

    // UPDATE: muda a quantidade de um item
    fun atualizarQuantidade(itemId: Long, quantidade: Int): Boolean {
        val valores = ContentValues()
        valores.put(COL_QUANTIDADE, quantidade.coerceIn(1, QUANTIDADE_MAXIMA))
        return writableDatabase.update(TABELA_SACOLA, valores, "$COL_ID = ?", arrayOf(itemId.toString())) > 0
    }

    /**
     * UPDATE: troca o tamanho de um item.
     * Se o cliente já tem esse produto no tamanho novo, junta as quantidades numa linha só.
     */
    fun trocarTamanho(email: String, item: ItemSacola, novoTamanho: String): Boolean {
        if (novoTamanho == item.tamanho) return true
        val db = writableDatabase
        db.beginTransaction()
        try {
            val outra = buscarLinhaSacola(db, email, item.produtoId, novoTamanho)
            if (outra != null) {
                val (idOutra, qtdOutra) = outra
                val valores = ContentValues()
                valores.put(COL_QUANTIDADE, (qtdOutra + item.quantidade).coerceAtMost(QUANTIDADE_MAXIMA))
                db.update(TABELA_SACOLA, valores, "$COL_ID = ?", arrayOf(idOutra.toString()))
                db.delete(TABELA_SACOLA, "$COL_ID = ?", arrayOf(item.id.toString()))
            } else {
                val valores = ContentValues()
                valores.put(COL_TAMANHO, novoTamanho)
                db.update(TABELA_SACOLA, valores, "$COL_ID = ?", arrayOf(item.id.toString()))
            }
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    // DELETE: remove um item da sacola
    fun removerDaSacola(itemId: Long): Boolean =
        writableDatabase.delete(TABELA_SACOLA, "$COL_ID = ?", arrayOf(itemId.toString())) > 0

    // ===================== USUÁRIOS =====================

    fun emailExiste(email: String): Boolean {
        readableDatabase.query(TABELA_USUARIOS, arrayOf(COL_ID), "$COL_EMAIL = ?",
            arrayOf(email), null, null, null).use { return it.count > 0 }
    }

    fun inserirUsuario(nome: String, email: String, cep: String, senha: String): Long {
        val valores = ContentValues()
        valores.put(COL_NOME, nome)
        valores.put(COL_EMAIL, email)
        valores.put(COL_CEP, cep)
        valores.put(COL_SENHA, senha)
        return writableDatabase.insert(TABELA_USUARIOS, null, valores)
    }

    // Login: devolve o nome se e-mail e senha estiverem certos, senão null
    fun validarLogin(email: String, senha: String): String? {
        readableDatabase.query(TABELA_USUARIOS, arrayOf(COL_NOME),
            "$COL_EMAIL = ? AND $COL_SENHA = ?", arrayOf(email, senha), null, null, null).use {
            return if (it.moveToFirst()) it.getString(0) else null
        }
    }
}
