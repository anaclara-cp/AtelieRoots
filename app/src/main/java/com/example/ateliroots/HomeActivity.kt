package com.example.ateliroots

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeActivity : AppCompatActivity() {

    private lateinit var atalhoSacola: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val tvBoasVindas = findViewById<TextView>(R.id.tv_boas_vindas)
        val atalhoCatalogo = findViewById<View>(R.id.atalho_catalogo)
        atalhoSacola = findViewById(R.id.atalho_sacola)
        val atalhoSair = findViewById<View>(R.id.atalho_sair)

        // Recebe o parâmetro vindo do Login ou do Cadastro (CHAVE_NOME / CHAVE_EMAIL)
        val nome = intent.getStringExtra("CHAVE_NOME") ?: Sessao.nome(this)
        val email = intent.getStringExtra("CHAVE_EMAIL") ?: Sessao.email(this)

        val usuario = when {
            !nome.isNullOrBlank() -> nome.split(" ").first()
            !email.isNullOrBlank() -> email.substringBefore("@")
            else -> "visitante"
        }
        tvBoasVindas.text = "Olá, $usuario!"

        // Preenche os três cards de atalho (mesmo layout reaproveitado com <include>)
        configurarAtalho(atalhoCatalogo, R.drawable.ic_grid, "Ver catálogo", "Blusas, saias e bolsas")
        configurarAtalho(atalhoSacola, R.drawable.ic_shopping_bag, "Minha sacola", "Carregando…")
        configurarAtalho(atalhoSair, R.drawable.ic_logout, "Sair", "Encerrar a sessão")

        atalhoCatalogo.setOnClickListener {
            startActivity(Intent(this, CatalogoActivity::class.java))
        }
        atalhoSacola.setOnClickListener {
            startActivity(Intent(this, SacolaActivity::class.java))
        }
        atalhoSair.setOnClickListener {
            Sessao.sair(this)
            Toast.makeText(this, "Até logo!", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    // Atualiza o subtítulo da sacola sempre que a Home volta a aparecer
    override fun onResume() {
        super.onResume()
        val email = Sessao.exigirLogin(this) ?: return
        lifecycleScope.launch {
            val qtd = withContext(Dispatchers.IO) {
                DatabaseHelper.getInstance(this@HomeActivity).contarItensSacola(email)
            }
            atalhoSacola.findViewById<TextView>(R.id.tv_sub_atalho).text =
                if (qtd == 0) "Sua sacola está vazia" else "${textoItens(qtd)} na sacola"
        }
    }

    private fun configurarAtalho(card: View, icone: Int, titulo: String, subtitulo: String) {
        card.findViewById<ImageView>(R.id.img_atalho).setImageResource(icone)
        card.findViewById<TextView>(R.id.tv_titulo_atalho).text = titulo
        card.findViewById<TextView>(R.id.tv_sub_atalho).text = subtitulo
    }
}
