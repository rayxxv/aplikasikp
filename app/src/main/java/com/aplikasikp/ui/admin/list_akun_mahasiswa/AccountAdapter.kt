package com.aplikasikp.ui.admin.list_akun_mahasiswa

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.databinding.ItemUserAccountBinding

class AccountAdapter(
    private val onItemClick: (AccountUiItem) -> Unit
) : RecyclerView.Adapter<AccountAdapter.ViewHolder>() {

    private var items = emptyList<AccountUiItem>()

    fun submitList(newList: List<AccountUiItem>) {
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
        fun bind(account: AccountUiItem) {
            binding.textUserName.text = account.name
            binding.textUserIdentifier.text = account.identifier
            binding.textUserEmail.text = account.email

            val context = binding.root.context
            if (account.aktif) {
                binding.chipUserStatus.text = "AKTIF"
                binding.chipUserStatus.backgroundTintList = ContextCompat.getColorStateList(context, R.color.secondary_container)
                binding.chipUserStatus.setTextColor(ContextCompat.getColor(context, R.color.success))
            } else {
                binding.chipUserStatus.text = "NON-AKTIF"
                binding.chipUserStatus.backgroundTintList = ContextCompat.getColorStateList(context, R.color.error_container)
                binding.chipUserStatus.setTextColor(ContextCompat.getColor(context, R.color.on_error_container))
            }

            binding.root.setOnClickListener {
                onItemClick(account)
            }
        }
    }
}
