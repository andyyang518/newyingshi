package com.andyyang.newyingshi.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.andyyang.newyingshi.R
import com.andyyang.newyingshi.data.VodItem
import com.andyyang.newyingshi.databinding.ItemVodBinding

class VodAdapter(
    private val onClick: (VodItem) -> Unit
) : RecyclerView.Adapter<VodAdapter.VodViewHolder>() {

    private val items = mutableListOf<VodItem>()

    fun submit(list: List<VodItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VodViewHolder {
        val binding = ItemVodBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VodViewHolder(binding)
    }

    override fun onBindViewHolder(holder: VodViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class VodViewHolder(private val binding: ItemVodBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: VodItem) {
            binding.tvName.text = item.vodName
            binding.tvRemarks.text = item.vodRemarks
            if (item.vodPic.isNotBlank()) {
                binding.ivPoster.load(item.vodPic) {
                    crossfade(true)
                    error(R.drawable.item_focus_bg)
                }
            }
            binding.root.setOnClickListener { onClick(item) }
        }
    }
}
