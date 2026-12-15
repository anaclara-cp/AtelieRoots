package com.example.ateliroots

import java.util.Locale

// Formata um valor no padrão brasileiro, ex.: 119.9 -> "R$ 119,90"
fun formatarPreco(valor: Double): String =
    "R$ " + String.format(Locale.forLanguageTag("pt-BR"), "%.2f", valor)

// Escolhe a foto de acordo com a categoria do produto
fun imagemDaCategoria(categoria: String): Int = when (categoria) {
    "Saias" -> R.drawable.saia
    "Bolsas" -> R.drawable.bolsa
    else -> R.drawable.blusa
}

/**
 * Um produto do ateliê (uma linha da tabela "produtos").
 * "tamanhos" guarda os tamanhos disponíveis separados por vírgula, ex.: "P,M,G" ou "Único".
 */
data class Produto(
    val id: Long = 0,
    val nome: String,
    val categoria: String,
    val tamanhos: String,
    val preco: Double,
    val descricao: String
) {
    fun precoFormatado(): String = formatarPreco(preco)
    fun imagemRes(): Int = imagemDaCategoria(categoria)

    // "P,M,G" -> ["P", "M", "G"]
    fun listaTamanhos(): List<String> = tamanhos.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

/**
 * Um item da sacola (linha da tabela "sacola" junto com os dados do produto).
 */
data class ItemSacola(
    val id: Long,
    val produtoId: Long,
    val nome: String,
    val categoria: String,
    val tamanhosDisponiveis: String,
    val tamanho: String,
    val quantidade: Int,
    val precoUnitario: Double
) {
    fun subtotal(): Double = precoUnitario * quantidade
    fun imagemRes(): Int = imagemDaCategoria(categoria)
    fun listaTamanhos(): List<String> = tamanhosDisponiveis.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
