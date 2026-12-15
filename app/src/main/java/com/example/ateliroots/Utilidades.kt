package com.example.ateliroots

import android.content.Context
import android.view.MenuItem
import android.view.View
import android.widget.ArrayAdapter
import android.widget.TextView

/**
 * Funções pequenas usadas em várias telas.
 */

// Adapter do Spinner com os layouts estilizados (item_spinner e item_spinner_dropdown)
fun criarAdapterSpinner(context: Context, opcoes: Array<String>): ArrayAdapter<String> {
    val adapter = ArrayAdapter(context, R.layout.item_spinner, opcoes)
    adapter.setDropDownViewResource(R.layout.item_spinner_dropdown)
    return adapter
}

// Configura o ícone de sacola da toolbar: clique abre a sacola
fun configurarAcaoSacola(item: MenuItem?, aoClicar: () -> Unit) {
    item?.actionView?.setOnClickListener { aoClicar() }
}

// Atualiza a bolinha com a quantidade de itens (some quando é zero)
fun atualizarContadorSacola(item: MenuItem?, quantidade: Int) {
    val contador = item?.actionView?.findViewById<TextView>(R.id.tv_contador_sacola) ?: return
    if (quantidade > 0) {
        contador.text = if (quantidade > 99) "99+" else quantidade.toString()
        contador.visibility = View.VISIBLE
    } else {
        contador.visibility = View.GONE
    }
    item.actionView?.contentDescription = "Minha sacola: $quantidade itens"
}

// "1 item" / "3 itens"
fun textoItens(quantidade: Int): String = if (quantidade == 1) "1 item" else "$quantidade itens"
