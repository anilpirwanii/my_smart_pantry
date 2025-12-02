package com.example.mysmartpantry.ui.main.budget

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R

class MonthlyHistoryAdapter :
    RecyclerView.Adapter<MonthlyHistoryAdapter.Holder>() {

    private val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private var data = List(12) { 0.0 }

    fun submitList(list: List<Double>) {
        data = list
        notifyDataSetChanged()
    }

    class Holder(item: View) : RecyclerView.ViewHolder(item) {
        val title: TextView = item.findViewById(R.id.monthName)
        val total: TextView = item.findViewById(R.id.monthTotal)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_month_total, parent, false)
        return Holder(v)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.title.text = months[position]
        holder.total.text = "$" + String.format("%.2f", data[position])
    }

    override fun getItemCount() = 12
}
