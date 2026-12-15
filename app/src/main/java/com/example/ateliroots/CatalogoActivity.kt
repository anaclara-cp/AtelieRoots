package com.example.ateliroots

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CatalogoActivity : AppCompatActivity() {

    private lateinit var adapter: ProdutoAdapter
    private lateinit var spinnerCategoria: Spinner
    private lateinit var chipsTamanho: ChipGroup
    private lateinit var tvResultado: TextView
    private lateinit var recycler: RecyclerView
    private lateinit var layoutVazio: View
    private var itemSacola: MenuItem? = null
    private var email: String? = null

    // Guarda a consulta em andamento para cancelar se o filtro mudar de novo
    private var jobCarregar: Job? = null

    // Opções do Spinner de categoria
    private val categorias = arrayOf("Todas", "Blusas", "Saias", "Bolsas")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_catalogo)

        email = Sessao.exigirLogin(this) ?: return

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        spinnerCategoria = findViewById(R.id.spinner_categoria)
        chipsTamanho = findViewById(R.id.chips_tamanho)
        tvResultado = findViewById(R.id.tv_resultado_filtro)
        recycler = findViewById(R.id.recycler_produtos)
        layoutVazio = findViewById(R.id.layout_vazio)
        val btnLimpar = findViewById<MaterialButton>(R.id.btn_limpar_filtros)

        toolbar.setNavigationOnClickListener { finish() }

        // Ícone de sacola com contador na toolbar
        itemSacola = toolbar.menu.findItem(R.id.action_sacola)
        configurarAcaoSacola(itemSacola) {
            startActivity(Intent(this, SacolaActivity::class.java))
        }

        // RecyclerView em grade. O número de colunas vem de res/values*/integers.xml:
        // 2 colunas em pé, 3 em tela larga (deitado).
        adapter = ProdutoAdapter { produto -> abrirProduto(produto) }
        recycler.layoutManager = GridLayoutManager(this, resources.getInteger(R.integer.colunas_catalogo))
        recycler.setHasFixedSize(true) // o tamanho da lista na tela não depende do conteúdo
        recycler.adapter = adapter     // criado UMA vez; depois só recebe listas novas (submitList)

        // Spinner de categoria
        spinnerCategoria.adapter = criarAdapterSpinner(this, categorias)
        spinnerCategoria.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                carregarProdutos()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Chips de tamanho: qualquer mudança refaz o filtro
        chipsTamanho.setOnCheckedStateChangeListener { _, _ -> carregarProdutos() }

        // Botão do estado vazio
        btnLimpar.setOnClickListener {
            chipsTamanho.clearCheck()
            spinnerCategoria.setSelection(0)
        }
    }

    // onResume roda sempre que a tela volta a aparecer: atualiza lista e contador da sacola
    override fun onResume() {
        super.onResume()
        if (email == null) return
        carregarProdutos()
        atualizarContador()
    }

    // Busca os produtos no banco (thread IO) e aplica os filtros de categoria e tamanho
    private fun carregarProdutos() {
        val categoria = spinnerCategoria.selectedItem?.toString() ?: "Todas"
        val tamanhos = chipsTamanho.checkedChipIds.map { findViewById<Chip>(it).text.toString() }

        jobCarregar?.cancel()
        jobCarregar = lifecycleScope.launch {
            val lista = withContext(Dispatchers.IO) {
                val todos = DatabaseHelper.getInstance(this@CatalogoActivity).listarProdutos(categoria)
                if (tamanhos.isEmpty()) todos
                else todos.filter { produto -> produto.listaTamanhos().any { it in tamanhos } }
            }

            // De volta na thread principal: atualiza a tela
            adapter.submitList(lista)
            val vazio = lista.isEmpty()
            layoutVazio.visibility = if (vazio) View.VISIBLE else View.GONE
            recycler.visibility = if (vazio) View.GONE else View.VISIBLE

            tvResultado.text = buildString {
                append(if (lista.size == 1) "1 produto" else "${lista.size} produtos")
                if (categoria != "Todas") append(" · $categoria")
                if (tamanhos.isNotEmpty()) append(" · Tamanho ${tamanhos.joinToString(", ")}")
            }
        }
    }

    private fun atualizarContador() {
        val emailAtual = email ?: return
        lifecycleScope.launch {
            val qtd = withContext(Dispatchers.IO) {
                DatabaseHelper.getInstance(this@CatalogoActivity).contarItensSacola(emailAtual)
            }
            atualizarContadorSacola(itemSacola, qtd)
        }
    }

    // Abre o detalhe passando só o id do produto
    private fun abrirProduto(produto: Produto) {
        val intent = Intent(this, ProdutoActivity::class.java)
        intent.putExtra(ProdutoActivity.CHAVE_ID_PRODUTO, produto.id)
        startActivity(intent)
    }
}
