package com.aplikasikp.ui.notifikasi

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.databinding.ItemNotificationBinding
import com.aplikasikp.domain.model.Notifikasi
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class NotifikasiAdapter(
    private val onItemClick: (Notifikasi) -> Unit
) : RecyclerView.Adapter<NotifikasiAdapter.ViewHolder>() {

    private var items = emptyList<Notifikasi>()

    fun submitList(newList: List<Notifikasi>) {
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
        val binding = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemNotificationBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(notif: Notifikasi) {
            binding.textNotifTitle.text = notif.judul
            binding.textNotifMessage.text = notif.pesan
            binding.textNotifTime.text = formatInstantDate(notif.createdAt)

            val context = binding.root.context
            if (!notif.isRead) {
                binding.viewUnreadIndicator.isVisible = true
                binding.cardNotification.setCardBackgroundColor(ContextCompat.getColorStateList(context, R.color.notification_unread_bg))
                binding.textNotifTitle.setTypeface(null, android.graphics.Typeface.BOLD)
                binding.textNotifTitle.setTextColor(ContextCompat.getColor(context, R.color.on_surface))
                binding.textNotifMessage.setTextColor(ContextCompat.getColor(context, R.color.primary))
            } else {
                binding.viewUnreadIndicator.isVisible = false
                binding.cardNotification.setCardBackgroundColor(ContextCompat.getColorStateList(context, R.color.card_default))
                binding.textNotifTitle.setTypeface(null, android.graphics.Typeface.NORMAL)
                binding.textNotifTitle.setTextColor(ContextCompat.getColor(context, R.color.outline))
                binding.textNotifMessage.setTextColor(ContextCompat.getColor(context, R.color.outline))
            }

            binding.root.setOnClickListener {
                onItemClick(notif)
            }
        }

        private fun formatInstantDate(instant: Instant): String {
            val local = instant.toLocalDateTime(TimeZone.currentSystemDefault())
            return "%02d/%02d/%04d %02d:%02d".format(local.dayOfMonth, local.monthNumber, local.year, local.hour, local.minute)
        }
    }
}
