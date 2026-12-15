package com.example.ateliroots

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

/**
 * Adapter customizado da grade do catálogo.
 * ListAdapter + DiffUtil: ao receber uma lista nova (submitList), ele compara com a antiga
 * e atualiza só os cards que mudaram, em segundo plano, em vez de redesenhar tudo.
 */
class ProdutoAdapter(
    private val aoClicar: (Produto) -> Unit
) : ListAdapter<Produto, ProdutoAdapter.ProdutoViewHolder>(DIFF) {

    companion object {
        // Regras para o DiffUtil saber o que mudou
        private val DIFF = object : DiffUtil.ItemCallback<Produto>() {
            // Mesmo produto? (compara o id)
            override fun areItemsTheSame(antigo: Produto, novo: Produto) = antigo.id == novo.id
            // Mesmo conteúdo? (data class compara todos os campos)
            override fun areContentsTheSame(antigo: Produto, novo: Produto) = antigo == novo
        }
    }

    // Guarda as views de um card para não chamar findViewById toda hora
    class ProdutoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgProduto: ImageView = itemView.findViewById(R.id.img_item_produto)
        val tvCategoria: TextView = itemView.findViewById(R.id.tv_item_categoria)
        val tvNome: TextView = itemView.findViewById(R.id.tv_item_nome)
        val tvPreco: TextView = itemView.findViewById(R.id.tv_item_preco)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProdutoViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_produto, parent, false)
        return ProdutoViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProdutoViewHolder, position: Int) {
        val produto = getItem(position)
        holder.imgProduto.setImageResource(produto.imagemRes())
        holder.tvCategoria.text = produto.categoria
        holder.tvNome.text = produto.nome
        holder.tvPreco.text = produto.precoFormatado()
        holder.itemView.contentDescription = "${produto.nome}, ${produto.precoFormatado()}"
        holder.itemView.setOnClickListener { aoClicar(produto) }
    }
}
