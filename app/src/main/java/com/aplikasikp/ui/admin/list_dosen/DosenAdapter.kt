package com.aplikasikp.ui.admin.list_dosen

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.databinding.ItemUserAccountBinding
import com.aplikasikp.domain.model.Dosen

class DosenAdapter(
    private val onItemClick: (Dosen) -> Unit
) : RecyclerView.Adapter<DosenAdapter.ViewHolder>() {

    private var items = emptyList<Dosen>()

    fun submitList(newList: List<Dosen>) {
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = items.size
            override fun getNewListSize() = newList.size
            override fun areItemsTheSame(oldPos: Int, newPos: Int) =
                items[oldPos].id == newList[newPos].id
            override fun areContentsTheSame(oldPos: Int, newPos: Int) =
                items[oldPos] == newList[newPos]
        })
        items = newList
        diff.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemUserAccountBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemUserAccountBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(dosen: Dosen) {
            binding.textUserName.text = dosen.nama
            binding.textUserIdentifier.text = "NIP: ${dosen.nip}"
            binding.textUserEmail.text = dosen.email

            val context = binding.root.context
            if (dosen.aktif) {
                binding.chipUserStatus.text = if (dosen.isKoordinator) "KOORDINATOR" else "AKTIF"
                binding.chipUserStatus.backgroundTintList = ContextCompat.getColorStateList(context, R.color.secondary_container)
                binding.chipUserStatus.setTextColor(ContextCompat.getColor(context, R.color.success))
            } else {
                binding.chipUserStatus.text = "NON-AKTIF"
                binding.chipUserStatus.backgroundTintList = ContextCompat.getColorStateList(context, R.color.error_container)
                binding.chipUserStatus.setTextColor(ContextCompat.getColor(context, R.color.on_error_container))
            }

            binding.root.setOnClickListener {
                onItemClick(dosen)
            }
        }
    }
}
