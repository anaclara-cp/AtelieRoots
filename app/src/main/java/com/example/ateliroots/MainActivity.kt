package com.example.ateliroots

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Tela de Login
class MainActivity : AppCompatActivity() {

    private lateinit var raiz: View
    private lateinit var tilEmail: TextInputLayout
    private lateinit var tilSenha: TextInputLayout
    private lateinit var editEmail: TextInputEditText
    private lateinit var editSenha: TextInputEditText
    private lateinit var btnEntrar: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        raiz = findViewById(R.id.raiz_login)
        tilEmail = findViewById(R.id.til_email)
        tilSenha = findViewById(R.id.til_senha)
        editEmail = findViewById(R.id.edit_email)
        editSenha = findViewById(R.id.edit_senha)
        btnEntrar = findViewById(R.id.btn_entrar)
        val tvCadastro = findViewById<TextView>(R.id.tv_cadastro)

        btnEntrar.setOnClickListener { tentarEntrar() }

        // "Concluir" no teclado também faz login
        editSenha.setOnEditorActionListener { _, acao, _ ->
            if (acao == EditorInfo.IME_ACTION_DONE) { tentarEntrar(); true } else false
        }

        tvCadastro.setOnClickListener {
            startActivity(Intent(this, CadastroActivity::class.java))
        }
    }

    private fun tentarEntrar() {
        val email = editEmail.text.toString().trim().lowercase()
        val senha = editSenha.text.toString().trim()

        // Limpa erros anteriores
        tilEmail.error = null
        tilSenha.error = null

        // Validações (mostram o erro embaixo do próprio campo)
        when {
            email.isEmpty() -> { tilEmail.error = "Informe o e-mail"; return }
            !email.contains("@") -> { tilEmail.error = "E-mail inválido"; return }
            senha.isEmpty() -> { tilSenha.error = "Informe a senha"; return }
            senha.length < 6 -> { tilSenha.error = "Senha muito curta"; return }
        }

        btnEntrar.isEnabled = false // evita clique duplo enquanto consulta o banco

        // Consulta o banco fora da thread principal e volta para a Main para mexer na tela
        lifecycleScope.launch {
            val nomeUsuario = withContext(Dispatchers.IO) {
                DatabaseHelper.getInstance(this@MainActivity).validarLogin(email, senha)
            }
            btnEntrar.isEnabled = true

            if (nomeUsuario == null) {
                Snackbar.make(raiz, "E-mail ou senha incorretos", Snackbar.LENGTH_LONG).show()
            } else {
                // Guarda a sessão (a sacola é por usuário) e vai para a Home
                Sessao.entrar(this@MainActivity, email, nomeUsuario)
                val intent = Intent(this@MainActivity, HomeActivity::class.java)
                intent.putExtra("CHAVE_EMAIL", email)
                intent.putExtra("CHAVE_NOME", nomeUsuario)
                startActivity(intent)
                finish()
            }
        }
    }
}
