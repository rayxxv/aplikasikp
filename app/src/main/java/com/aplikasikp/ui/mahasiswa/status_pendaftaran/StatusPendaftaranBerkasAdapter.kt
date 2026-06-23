package com.aplikasikp.ui.mahasiswa.status_pendaftaran

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.databinding.ItemBerkasBinding
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.enums.StatusVerifikasi

class StatusPendaftaranBerkasAdapter(
    private val onItemClick: (BerkasMetadata) -> Unit
) : RecyclerView.Adapter<StatusPendaftaranBerkasAdapter.ViewHolder>() {

    private var items = emptyList<BerkasMetadata>()
    private var isRevisiMode = false

    fun submitList(newList: List<BerkasMetadata>, isRevisi: Boolean) {
        val oldItems = items
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = oldItems.size
            override fun getNewListSize() = newList.size
            override fun areItemsTheSame(oldPos: Int, newPos: Int) =
                oldItems[oldPos].id == newList[newPos].id
            override fun areContentsTheSame(oldPos: Int, newPos: Int) =
                oldItems[oldPos] == newList[newPos] && isRevisiMode == isRevisi
        })
        items = newList
        isRevisiMode = isRevisi
        diff.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemBerkasBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemBerkasBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(berkas: BerkasMetadata) {
            binding.textBerkasTitle.text = when (berkas.kategori) {
                KategoriBerkas.SURAT_PERSETUJUAN_MITRA -> "Surat Persetujuan Mitra"
                KategoriBerkas.TRANSKRIP_NILAI -> "Transkrip Nilai"
                KategoriBerkas.FORM_PENDAFTARAN_KP -> "Form Pendaftaran KP"
                KategoriBerkas.LAINNYA -> "Lainnya"
            }

            val hintText = if (isRevisiMode && (berkas.statusVerifikasi == StatusVerifikasi.REVISI || berkas.statusVerifikasi == StatusVerifikasi.DITOLAK)) {
                "Ketuk untuk mengunggah berkas pengganti"
            } else {
                "Ketuk untuk melihat detail berkas"
            }
            binding.textBerkasHint.text = hintText

            binding.chipBerkasStatus.text = when (berkas.statusVerifikasi) {
                StatusVerifikasi.MENUNGGU -> "Menunggu"
                StatusVerifikasi.DIVERIFIKASI -> "Diverifikasi"
                StatusVerifikasi.DITOLAK -> "Ditolak"
                StatusVerifikasi.REVISI -> "Revisi"
            }

            val context = binding.root.context
            val (bgColor, textColor) = when (berkas.statusVerifikasi) {
                StatusVerifikasi.MENUNGGU -> Pair(R.color.surface_variant, R.color.on_surface_variant)
                StatusVerifikasi.DIVERIFIKASI -> Pair(R.color.secondary_container, R.color.success)
                StatusVerifikasi.DITOLAK -> Pair(R.color.error_container, R.color.on_error_container)
                StatusVerifikasi.REVISI -> Pair(R.color.error_container, R.color.warning)
            }
            binding.chipBerkasStatus.backgroundTintList = ContextCompat.getColorStateList(context, bgColor)
            binding.chipBerkasStatus.setTextColor(ContextCompat.getColor(context, textColor))

            binding.root.setOnClickListener {
                onItemClick(berkas)
            }
        }
    }
}
