package com.example.keuanganlite

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.keuanganlite.databinding.ItemTransactionBinding
import java.text.NumberFormat
import java.util.Locale

class TransactionAdapter(
    private val onEdit: (Transaction) -> Unit,
    private val onDelete: (Transaction) -> Unit
) : ListAdapter<Transaction, TransactionAdapter.VH>(DIFF) {

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Transaction>() {
            override fun areItemsTheSame(oldItem: Transaction, newItem: Transaction) =
                oldItem.key == newItem.key
            override fun areContentsTheSame(oldItem: Transaction, newItem: Transaction) =
                oldItem == newItem
        }
    }

    private val rupiah: NumberFormat = NumberFormat.getCurrencyInstance(Locale("in", "ID")).apply {
        maximumFractionDigits = 0
    }

    inner class VH(val b: ItemTransactionBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val t = getItem(position)
        val ctx = holder.itemView.context

        holder.b.tvTitle.text = t.title
        holder.b.tvDate.text = t.date

        val isMasuk = t.type.trim().equals("masuk", ignoreCase = true)
        val prefix = if (isMasuk) "+ " else "- "
        holder.b.tvAmount.text = prefix + rupiah.format(t.amount)

        val colorRes = if (isMasuk) android.R.color.holo_green_dark else android.R.color.holo_red_dark
        holder.b.tvAmount.setTextColor(ContextCompat.getColor(ctx, colorRes))

        holder.b.btnEdit.setOnClickListener { onEdit(t) }
        holder.b.btnDelete.setOnClickListener { onDelete(t) }
    }
}
