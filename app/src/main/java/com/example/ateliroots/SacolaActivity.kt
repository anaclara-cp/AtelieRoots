package com.example.ateliroots

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * "Minha sacola": aqui fica o CRUD do cliente.
 *  - READ: lista os itens do usuário logado
 *  - UPDATE: − / + na quantidade e troca de tamanho
 *  - DELETE: remover item (com AlertDialog de confirmação)
 *  (o CREATE acontece no botão "Adicionar à sacola" da ProdutoActivity)
 */
class SacolaActivity : AppCompatActivity() {

    companion object {
        // Número de exemplo do WhatsApp do ateliê (fictício), com DDI 55 + DDD
        const val WHATSAPP_ATELIE = "5591999999999"
    }

    private lateinit var email: String
    private lateinit var adapter: SacolaAdapter
    private lateinit var raiz: View
    private lateinit var recycler: RecyclerView
    private lateinit var layoutVazio: View
    private lateinit var rodape: View
    private lateinit var tvTotal: TextView
    private lateinit var tvQtdItens: TextView

    // Última lista carregada (usada para montar a mensagem do WhatsApp)
    private var itensAtuais: List<ItemSacola> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sacola)

        email = Sessao.exigirLogin(this) ?: return

        raiz = findViewById(R.id.raiz_sacola)
        recycler = findViewById(R.id.recycler_sacola)
        layoutVazio = findViewById(R.id.layout_vazio)
        rodape = findViewById(R.id.rodape_sacola)
        tvTotal = findViewById(R.id.tv_total)
        tvQtdItens = findViewById(R.id.tv_qtd_itens)
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        val btnFinalizar = findViewById<MaterialButton>(R.id.btn_finalizar)
        val btnVerCatalogo = findViewById<MaterialButton>(R.id.btn_ver_catalogo)

        toolbar.setNavigationOnClickListener { finish() }

        // Adapter criado uma vez só; as ações chamam o banco
        adapter = SacolaAdapter(
            aoMudarQuantidade = { item, novaQtd -> mudarQuantidade(item, novaQtd) },
            aoTrocarTamanho = { item -> escolherTamanho(item) },
            aoRemover = { item -> confirmarRemocao(item) }
        )
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.setHasFixedSize(true)
        recycler.adapter = adapter

        btnFinalizar.setOnClickListener { finalizarPeloWhatsApp() }

        // Estado vazio: vai para o catálogo
        btnVerCatalogo.setOnClickListener {
            startActivity(Intent(this, CatalogoActivity::class.java))
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::email.isInitialized) carregarSacola()
    }

    // READ: busca os itens no banco (IO) e atualiza a tela (Main)
    private fun carregarSacola() {
        lifecycleScope.launch {
            val itens = withContext(Dispatchers.IO) {
                DatabaseHelper.getInstance(this@SacolaActivity).listarSacola(email)
            }
            mostrarItens(itens)
        }
    }

    private fun mostrarItens(itens: List<ItemSacola>) {
        itensAtuais = itens
        adapter.submitList(itens)

        val vazia = itens.isEmpty()
        layoutVazio.visibility = if (vazia) View.VISIBLE else View.GONE
        recycler.visibility = if (vazia) View.GONE else View.VISIBLE
        rodape.visibility = if (vazia) View.GONE else View.VISIBLE

        val total = itens.sumOf { it.subtotal() }
        val qtd = itens.sumOf { it.quantidade }
        tvTotal.text = formatarPreco(total)
        tvQtdItens.text = textoItens(qtd)
    }

    // UPDATE: grava a nova quantidade e recarrega
    private fun mudarQuantidade(item: ItemSacola, novaQtd: Int) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                DatabaseHelper.getInstance(this@SacolaActivity).atualizarQuantidade(item.id, novaQtd)
            }
            carregarSacola()
        }
    }

    // UPDATE: diálogo com os tamanhos disponíveis do produto
    private fun escolherTamanho(item: ItemSacola) {
        val opcoes = item.listaTamanhos().toTypedArray()
        val atual = opcoes.indexOf(item.tamanho)
        MaterialAlertDialogBuilder(this)
            .setTitle("Trocar tamanho")
            .setSingleChoiceItems(opcoes, atual) { dialogo, posicao ->
                dialogo.dismiss()
                val novo = opcoes[posicao]
                if (novo == item.tamanho) return@setSingleChoiceItems
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        DatabaseHelper.getInstance(this@SacolaActivity).trocarTamanho(email, item, novo)
                    }
                    Snackbar.make(raiz, "Tamanho alterado para $novo", Snackbar.LENGTH_SHORT)
                        .setAnchorView(rodape).show()
                    carregarSacola()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    // DELETE: pede confirmação antes de remover
    private fun confirmarRemocao(item: ItemSacola) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Remover item")
            .setMessage("Tem certeza que deseja remover \"${item.nome}\" (${item.tamanho}) da sacola?")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Remover") { _, _ ->
                lifecycleScope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        DatabaseHelper.getInstance(this@SacolaActivity).removerDaSacola(item.id)
                    }
                    carregarSacola()
                    Snackbar.make(raiz, if (ok) "Item removido da sacola" else "Erro ao remover item",
                        Snackbar.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    /**
     * INTENT IMPLÍCITA: abre o WhatsApp (ou o navegador) com o pedido pronto.
     * Usa ACTION_VIEW com um link wa.me e o texto codificado na URL.
     */
    private fun finalizarPeloWhatsApp() {
        if (itensAtuais.isEmpty()) return
        val nome = Sessao.nome(this) ?: ""

        val mensagem = buildString {
            append("Olá! Gostaria de fazer este pedido no Ateliê Roots:\n\n")
            for (item in itensAtuais) {
                append("• ${item.quantidade}x ${item.nome} (tam. ${item.tamanho}) — ${formatarPreco(item.subtotal())}\n")
            }
            append("\nTotal: ${formatarPreco(itensAtuais.sumOf { it.subtotal() })}")
            if (nome.isNotBlank()) append("\nCliente: $nome ($email)")
        }

        val link = "https://wa.me/$WHATSAPP_ATELIE?text=" + Uri.encode(mensagem)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link))
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Snackbar.make(raiz, "Nenhum app encontrado para abrir o WhatsApp", Snackbar.LENGTH_LONG)
                .setAnchorView(rodape).show()
        }
    }
}
