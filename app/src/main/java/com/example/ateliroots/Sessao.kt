package com.example.ateliroots

import android.app.Activity
import android.content.Context
import android.content.Intent

/**
 * Guarda quem está logado usando SharedPreferences.
 * A sacola é por usuário, então as telas precisam saber o e-mail de quem entrou.
 */
object Sessao {
    private const val ARQUIVO = "sessao_atelie"
    private const val CHAVE_EMAIL = "email"
    private const val CHAVE_NOME = "nome"

    private fun prefs(context: Context) =
        context.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE)

    // Chamado no login e no cadastro
    fun entrar(context: Context, email: String, nome: String) {
        prefs(context).edit()
            .putString(CHAVE_EMAIL, email)
            .putString(CHAVE_NOME, nome)
            .apply()
    }

    fun email(context: Context): String? = prefs(context).getString(CHAVE_EMAIL, null)
    fun nome(context: Context): String? = prefs(context).getString(CHAVE_NOME, null)

    // Chamado no botão "Sair"
    fun sair(context: Context) {
        prefs(context).edit().clear().apply()
    }

    /**
     * Devolve o e-mail logado. Se ninguém estiver logado, volta para o Login
     * e fecha a tela atual (evita usar a sacola sem usuário).
     */
    fun exigirLogin(activity: Activity): String? {
        val email = email(activity)
        if (email == null) {
            val intent = Intent(activity, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            activity.startActivity(intent)
            activity.finish()
        }
        return email
    }
}
