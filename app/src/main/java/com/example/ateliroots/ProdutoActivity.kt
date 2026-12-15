package com.example.ateliroots

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProdutoActivity : AppCompatActivity() {

    companion object {
        // Chave usada no putExtra/getLongExtra para passar o id do produto
        const val CHAVE_ID_PRODUTO = "CHAVE_ID_PRODUTO"

        // Número de exemplo da artesã (fictício)
        const val TELEFONE_ARTESA = "91999999999"

        // Chaves para não perder o estado ao girar a tela
        private const val ESTADO_QTD = "quantidade"
        private const val ESTADO_FAVORITO = "favorito"
        private const val ESTADO_TAMANHO = "tamanho"
    }

    private var idProduto: Long = -1
    private var produto: Produto? = null
    private var email: String? = null
    private var quantidade = 1
    private var favorito = false

    private lateinit var raiz: View
    private lateinit var barraInferior: View
    private lateinit var imgProduto: ImageView
    private lateinit var tvNome: TextView
    private lateinit var tvPreco: TextView
    private lateinit var chipCategoria: Chip
    private lateinit var chipsTamanho: ChipGroup
    private lateinit var tvQuantidade: TextView
    private lateinit var tvDescricao: TextView
    private lateinit var btnMenos: MaterialButton
    private lateinit var btnMais: MaterialButton
    private var itemFavorito: MenuItem? = null
    private var itemSacola: MenuItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_produto)

        email = Sessao.exigirLogin(this) ?: return

        raiz = findViewById(R.id.raiz_produto)
        barraInferior = findViewById(R.id.barra_inferior)
        imgProduto = findViewById(R.id.img_produto)
        tvNome = findViewById(R.id.tv_nome_produto)
        tvPreco = findViewById(R.id.tv_preco_produto)
        chipCategoria = findViewById(R.id.chip_categoria)
        chipsTamanho = findViewById(R.id.chips_tamanho_produto)
        tvQuantidade = findViewById(R.id.tv_quantidade)
        tvDescricao = findViewById(R.id.tv_descricao)
        btnMenos = findViewById(R.id.btn_menos)
        btnMais = findViewById(R.id.btn_mais)
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        val btnCompartilhar = findViewById<MaterialButton>(R.id.btn_compartilhar)
        val btnFalarArtesa = findViewById<MaterialButton>(R.id.btn_falar_artesa)
        val btnAdicionar = findViewById<MaterialButton>(R.id.btn_adicionar_sacola)

        // Recupera o estado se a tela foi recriada (ex.: girou o celular)
        if (savedInstanceState != null) {
            quantidade = savedInstanceState.getInt(ESTADO_QTD, 1)
            favorito = savedInstanceState.getBoolean(ESTADO_FAVORITO, false)
        }

        // Id recebido do Catálogo pelo putExtra (-1 se não veio nada)
        idProduto = intent.getLongExtra(CHAVE_ID_PRODUTO, -1)

        // Toolbar: voltar, favorito (coração) e sacola com contador
        toolbar.setNavigationOnClickListener { finish() }
        itemFavorito = toolbar.menu.findItem(R.id.action_favorito)
        itemSacola = toolbar.menu.findItem(R.id.action_sacola)
        atualizarIconeFavorito()
        toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_favorito) { alternarFavorito(); true } else false
        }
        configurarAcaoSacola(itemSacola) { abrirSacola() }

        // Quantidade − / +
        mostrarQuantidade()
        btnMenos.setOnClickListener { quantidade--; mostrarQuantidade() }
        btnMais.setOnClickListener { quantidade++; mostrarQuantidade() }

        btnAdicionar.setOnClickListener { adicionarNaSacola() }

        // INTENT IMPLÍCITA 1: compartilhar nome e preço (ACTION_SEND)
        btnCompartilhar.setOnClickListener {
            val p = produto ?: return@setOnClickListener
            val texto = "Olha que lindo no Ateliê Roots: ${p.nome} por ${p.precoFormatado()}!"
            val intent = Intent(Intent.ACTION_SEND)
            intent.type = "text/plain"
            intent.putExtra(Intent.EXTRA_TEXT, texto)
            startActivity(Intent.createChooser(intent, "Compartilhar produto"))
        }

        // INTENT IMPLÍCITA 2: abrir o discador com o número da artesã (ACTION_DIAL)
        btnFalarArtesa.setOnClickListener {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$TELEFONE_ARTESA"))
            try {
                startActivity(intent)
            } catch (e: ActivityNotFoundException) {
                mostrarMensagem("Nenhum app de telefone encontrado")
            }
        }

        carregarProduto(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        atualizarContador()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(ESTADO_QTD, quantidade)
        outState.putBoolean(ESTADO_FAVORITO, favorito)
        outState.putString(ESTADO_TAMANHO, tamanhoEscolhido())
    }

    // Busca o produto no banco (thread IO) pelo id e mostra na tela (Main)
    private fun carregarProduto(estadoSalvo: Bundle?) {
        lifecycleScope.launch {
            val p = withContext(Dispatchers.IO) {
                DatabaseHelper.getInstance(this@ProdutoActivity).buscarProdutoPorId(idProduto)
            }
            if (p == null) {
                finish()
                return@launch
            }
            produto = p
            tvNome.text = p.nome
            tvPreco.text = p.precoFormatado()
            chipCategoria.text = p.categoria
            tvDescricao.text = p.descricao.ifBlank { "Sem descrição" }
            imgProduto.setImageResource(p.imagemRes())
            imgProduto.contentDescription = "Foto: ${p.nome}"
            montarChipsTamanho(p, estadoSalvo)
        }
    }

    // Cria um chip para cada tamanho disponível do produto (ex.: P, M, G)
    private fun montarChipsTamanho(p: Produto, estadoSalvo: Bundle?) {
        chipsTamanho.removeAllViews()
        val tamanhos = p.listaTamanhos()
        // Tamanho que estava marcado antes de girar a tela (se houver)
        val marcadoAntes = estadoSalvo?.getString(ESTADO_TAMANHO)
        for (tamanho in tamanhos) {
            val chip = LayoutInflater.from(this)
                .inflate(R.layout.chip_tamanho, chipsTamanho, false) as Chip
            chip.id = View.generateViewId()
            chip.text = tamanho
            chipsTamanho.addView(chip)
            if (tamanho == marcadoAntes) chip.isChecked = true
        }
        // Se só existe um tamanho (ex.: bolsa "Único"), já deixa marcado
        if (tamanhos.size == 1) {
            (chipsTamanho.getChildAt(0) as Chip).isChecked = true
        }
    }

    // Texto do chip de tamanho marcado (ou null se nenhum)
    private fun tamanhoEscolhido(): String? {
        val idChip = chipsTamanho.checkedChipId
        if (idChip == View.NO_ID) return null
        return chipsTamanho.findViewById<Chip>(idChip).text.toString()
    }

    // CREATE na sacola (ou soma a quantidade se o mesmo tamanho já estiver lá)
    private fun adicionarNaSacola() {
        val p = produto ?: return
        val emailAtual = email ?: return
        val tamanho = tamanhoEscolhido()
        if (tamanho == null) {
            mostrarMensagem("Escolha um tamanho")
            return
        }
        val qtd = quantidade

        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                DatabaseHelper.getInstance(this@ProdutoActivity)
                    .adicionarNaSacola(emailAtual, p.id, tamanho, qtd)
            }
            if (ok) {
                val texto = "Adicionado à sacola: $qtd × ${p.nome} ($tamanho)"
                Snackbar.make(raiz, texto, Snackbar.LENGTH_LONG)
                    .setAnchorView(barraInferior) // aparece acima do rodapé
                    .setAction("Ver sacola") { abrirSacola() }
                    .show()
                quantidade = 1
                mostrarQuantidade()
                atualizarContador()
            } else {
                mostrarMensagem("Não foi possível adicionar à sacola")
            }
        }
    }

    private fun mostrarQuantidade() {
        quantidade = quantidade.coerceIn(1, DatabaseHelper.QUANTIDADE_MAXIMA)
        tvQuantidade.text = quantidade.toString()
        btnMenos.isEnabled = quantidade > 1
        btnMais.isEnabled = quantidade < DatabaseHelper.QUANTIDADE_MAXIMA
    }

    // Favorito (já existia como CheckBox; agora é o coração da toolbar)
    private fun alternarFavorito() {
        favorito = !favorito
        atualizarIconeFavorito()
        val nome = produto?.nome ?: "Produto"
        mostrarMensagem(if (favorito) "$nome adicionado aos favoritos" else "$nome removido dos favoritos")
    }

    private fun atualizarIconeFavorito() {
        itemFavorito?.setIcon(if (favorito) R.drawable.ic_favorite else R.drawable.ic_favorite_border)
        itemFavorito?.title = if (favorito) "Remover dos favoritos" else "Adicionar aos favoritos"
    }

    private fun atualizarContador() {
        val emailAtual = email ?: return
        lifecycleScope.launch {
            val qtd = withContext(Dispatchers.IO) {
                DatabaseHelper.getInstance(this@ProdutoActivity).contarItensSacola(emailAtual)
            }
            atualizarContadorSacola(itemSacola, qtd)
        }
    }

    private fun abrirSacola() {
        startActivity(Intent(this, SacolaActivity::class.java))
    }

    // Snackbar posicionada acima do botão fixo do rodapé
    private fun mostrarMensagem(texto: String) {
        Snackbar.make(raiz, texto, Snackbar.LENGTH_SHORT).setAnchorView(barraInferior).show()
    }
}
