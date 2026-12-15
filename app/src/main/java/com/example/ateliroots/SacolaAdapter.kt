package com.example.ateliroots

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

/**
 * Adapter da lista "Minha sacola".
 * As ações (− / + / trocar tamanho / remover) são repassadas para a SacolaActivity,
 * que é quem fala com o banco.
 */
class SacolaAdapter(
    private val aoMudarQuantidade: (ItemSacola, Int) -> Unit,
    private val aoTrocarTamanho: (ItemSacola) -> Unit,
    private val aoRemover: (ItemSacola) -> Unit
) : ListAdapter<ItemSacola, SacolaAdapter.ItemViewHolder>(DIFF) {

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ItemSacola>() {
            override fun areItemsTheSame(antigo: ItemSacola, novo: ItemSacola) = antigo.id == novo.id
            override fun areContentsTheSame(antigo: ItemSacola, novo: ItemSacola) = antigo == novo
        }
    }

    class ItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val img: ImageView = itemView.findViewById(R.id.img_item_sacola)
        val tvNome: TextView = itemView.findViewById(R.id.tv_nome_sacola)
        val tvPrecoUnit: TextView = itemView.findViewById(R.id.tv_preco_unit)
        val btnTamanho: MaterialButton = itemView.findViewById(R.id.btn_tamanho)
        val btnRemover: MaterialButton = itemView.findViewById(R.id.btn_remover)
        val btnMenos: MaterialButton = itemView.findViewById(R.id.btn_menos_sacola)
        val btnMais: MaterialButton = itemView.findViewById(R.id.btn_mais_sacola)
        val tvQtd: TextView = itemView.findViewById(R.id.tv_qtd_sacola)
        val tvSubtotal: TextView = itemView.findViewById(R.id.tv_subtotal)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ItemViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_sacola, parent, false)
        return ItemViewHolder(view)
    }

    override fun onBindViewHolder(holder: ItemViewHolder, position: Int) {
        val item = getItem(position)
        holder.img.setImageResource(item.imagemRes())
        holder.tvNome.text = item.nome
        holder.tvPrecoUnit.text = "${formatarPreco(item.precoUnitario)} cada"
        holder.tvQtd.text = item.quantidade.toString()
        holder.tvSubtotal.text = formatarPreco(item.subtotal())

        // Botão de tamanho: só deixa trocar se o produto tiver mais de um tamanho
        val podeTrocar = item.listaTamanhos().size > 1
        holder.btnTamanho.text = if (item.tamanho == "Único") "Tamanho único" else "Tamanho ${item.tamanho}"
        holder.btnTamanho.isEnabled = podeTrocar
        holder.btnTamanho.icon = if (podeTrocar)
            holder.itemView.context.getDrawable(R.drawable.ic_arrow_drop_down) else null
        holder.btnTamanho.setOnClickListener { aoTrocarTamanho(item) }

        // − desativado em 1 (para tirar da sacola usa-se o botão remover)
        holder.btnMenos.isEnabled = item.quantidade > 1
        holder.btnMais.isEnabled = item.quantidade < DatabaseHelper.QUANTIDADE_MAXIMA
        holder.btnMenos.setOnClickListener { aoMudarQuantidade(item, item.quantidade - 1) }
        holder.btnMais.setOnClickListener { aoMudarQuantidade(item, item.quantidade + 1) }

        holder.btnRemover.setOnClickListener { aoRemover(item) }
    }
}
