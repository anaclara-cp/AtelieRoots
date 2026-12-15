package com.example.ateliroots

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Tela de Cadastro de cliente
class CadastroActivity : AppCompatActivity() {

    // Resultado do cadastro no banco
    private enum class Resultado { OK, EMAIL_EXISTE, ERRO }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cadastro)

        val raiz = findViewById<View>(R.id.raiz_cadastro)
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        val tilNome = findViewById<TextInputLayout>(R.id.til_nome)
        val tilEmail = findViewById<TextInputLayout>(R.id.til_email_cad)
        val tilTelefone = findViewById<TextInputLayout>(R.id.til_telefone)
        val tilCep = findViewById<TextInputLayout>(R.id.til_cep)
        val tilSenha = findViewById<TextInputLayout>(R.id.til_senha_cad)
        val editNome = findViewById<TextInputEditText>(R.id.edit_nome)
        val editEmail = findViewById<TextInputEditText>(R.id.edit_email_cad)
        val editTelefone = findViewById<TextInputEditText>(R.id.edit_telefone)
        val editCep = findViewById<TextInputEditText>(R.id.edit_cep)
        val editSenha = findViewById<TextInputEditText>(R.id.edit_senha_cad)
        val checkTermos = findViewById<MaterialCheckBox>(R.id.check_termos)
        val checkPromo = findViewById<MaterialCheckBox>(R.id.check_promo)
        val btnCriarConta = findViewById<MaterialButton>(R.id.btn_criar_conta)

        // Seta de voltar da toolbar
        toolbar.setNavigationOnClickListener { finish() }

        btnCriarConta.setOnClickListener {
            val nome = editNome.text.toString().trim()
            val email = editEmail.text.toString().trim().lowercase()
            val telefone = editTelefone.text.toString().trim()
            val cep = editCep.text.toString().trim()
            val senha = editSenha.text.toString().trim()

            // Limpa os erros anteriores
            listOf(tilNome, tilEmail, tilTelefone, tilCep, tilSenha).forEach { it.error = null }

            // Validações (as mesmas de antes, agora com o erro no próprio campo)
            when {
                nome.isEmpty() -> { tilNome.error = "Informe seu nome"; return@setOnClickListener }
                email.isEmpty() -> { tilEmail.error = "Informe o e-mail"; return@setOnClickListener }
                !email.contains("@") -> { tilEmail.error = "E-mail inválido"; return@setOnClickListener }
                telefone.isEmpty() -> { tilTelefone.error = "Informe o telefone"; return@setOnClickListener }
                cep.length != 8 -> { tilCep.error = "O CEP deve ter 8 números"; return@setOnClickListener }
                senha.length < 6 -> { tilSenha.error = "A senha deve ter pelo menos 6 caracteres"; return@setOnClickListener }
                !checkTermos.isChecked -> {
                    Snackbar.make(raiz, "Você precisa aceitar os termos", Snackbar.LENGTH_LONG).show()
                    return@setOnClickListener
                }
            }

            btnCriarConta.isEnabled = false

            // Grava no banco fora da thread principal
            lifecycleScope.launch {
                val resultado = withContext(Dispatchers.IO) {
                    val db = DatabaseHelper.getInstance(this@CadastroActivity)
                    when {
                        db.emailExiste(email) -> Resultado.EMAIL_EXISTE
                        db.inserirUsuario(nome, email, cep, senha) == -1L -> Resultado.ERRO
                        else -> Resultado.OK
                    }
                }
                btnCriarConta.isEnabled = true

                when (resultado) {
                    Resultado.EMAIL_EXISTE -> tilEmail.error = "Este e-mail já está cadastrado"
                    Resultado.ERRO -> Snackbar.make(raiz, "Erro ao criar conta", Snackbar.LENGTH_LONG).show()
                    Resultado.OK -> {
                        // Toast aqui porque a tela fecha logo em seguida (a Snackbar sumiria junto)
                        val msg = if (checkPromo.isChecked) "Conta criada! Você receberá nossas promoções."
                                  else "Conta criada com sucesso!"
                        Toast.makeText(this@CadastroActivity, msg, Toast.LENGTH_SHORT).show()

                        Sessao.entrar(this@CadastroActivity, email, nome)
                        val intent = Intent(this@CadastroActivity, HomeActivity::class.java)
                        intent.putExtra("CHAVE_NOME", nome)
                        intent.putExtra("CHAVE_EMAIL", email)
                        // Limpa a pilha: voltar da Home não deve cair no cadastro/login
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    }
                }
            }
        }
    }
}
