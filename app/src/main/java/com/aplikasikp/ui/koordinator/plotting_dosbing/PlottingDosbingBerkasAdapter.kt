package com.aplikasikp.ui.koordinator.plotting_dosbing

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

class PlottingDosbingBerkasAdapter(
    private val onItemClick: (BerkasMetadata) -> Unit
) : RecyclerView.Adapter<PlottingDosbingBerkasAdapter.ViewHolder>() {

    private var items = emptyList<BerkasMetadata>()

    fun submitList(newList: List<BerkasMetadata>) {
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
                KategoriBerkas.SURAT_PERSETUJUAN_MITRA -> "Surat Persetujuan KP Mitra.pdf"
                KategoriBerkas.TRANSKRIP_NILAI -> "Transkrip Nilai.pdf"
                KategoriBerkas.FORM_PENDAFTARAN_KP -> "Form Pendaftaran KP.pdf"
                KategoriBerkas.LAINNYA -> "Lainnya.pdf"
            }

            binding.textBerkasHint.text = berkas.storagePath.substringAfterLast('/')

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
