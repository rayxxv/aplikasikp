package com.aplikasikp.ui.koordinator.riwayat_koordinator

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.databinding.ItemQueuePermohonanBinding
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusPermohonan
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class RiwayatKoordinatorAdapter(
    private val onItemClick: (PermohonanKP) -> Unit
) : RecyclerView.Adapter<RiwayatKoordinatorAdapter.ViewHolder>() {

    private var items = emptyList<PermohonanKP>()
    private var mahasiswaMap = emptyMap<String, Mahasiswa>()

    fun submitList(newList: List<PermohonanKP>, newMap: Map<String, Mahasiswa>) {
        val oldItems = items
        val oldMap = mahasiswaMap
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = oldItems.size
            override fun getNewListSize() = newList.size
            override fun areItemsTheSame(oldPos: Int, newPos: Int) =
                oldItems[oldPos].id == newList[newPos].id
            override fun areContentsTheSame(oldPos: Int, newPos: Int): Boolean {
                val old = oldItems[oldPos]
                val new = newList[newPos]
                return old == new && oldMap[old.mahasiswaId] == newMap[new.mahasiswaId]
            }
        })
        items = newList
        mahasiswaMap = newMap
        diff.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemQueuePermohonanBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemQueuePermohonanBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(permohonan: PermohonanKP) {
            val student = mahasiswaMap[permohonan.mahasiswaId]
            binding.textMahasiswaName.text = student?.nama ?: "Mahasiswa"
            binding.textMahasiswaNim.text = "NIM: ${student?.nim ?: permohonan.mahasiswaId}"

            val plottingDate = permohonan.plotting?.plottedAt
            if (plottingDate != null) {
                binding.textTimeLabel.text = "Plotted: ${formatInstantDate(plottingDate)}"
            } else {
                binding.textTimeLabel.text = "Diperbarui: ${formatInstantDate(permohonan.updatedAt)}"
            }

            binding.chipStatus.text = when (permohonan.status) {
                StatusPermohonan.DIAJUKAN -> "Diajukan"
                StatusPermohonan.SEDANG_DIVERIFIKASI -> "Sedang Diverifikasi"
                StatusPermohonan.REVISI -> "Revisi"
                StatusPermohonan.DITOLAK -> "Ditolak"
                StatusPermohonan.TIDAK_DISETUJUI -> "Tidak Disetujui"
                StatusPermohonan.SAH -> "Diverifikasi"
                StatusPermohonan.DIPLOTTING -> "Disetujui"
            }

            val context = binding.root.context
            val (bgColor, textColor) = when (permohonan.status) {
                StatusPermohonan.DIAJUKAN -> Pair(R.color.surface_variant, R.color.on_surface_variant)
                StatusPermohonan.SEDANG_DIVERIFIKASI -> Pair(R.color.primary_container, R.color.on_primary_container)
                StatusPermohonan.REVISI -> Pair(R.color.error_container, R.color.warning)
                StatusPermohonan.DITOLAK -> Pair(R.color.error_container, R.color.on_error_container)
                StatusPermohonan.TIDAK_DISETUJUI -> Pair(R.color.error_container, R.color.on_error_container)
                StatusPermohonan.SAH -> Pair(R.color.surface_variant, R.color.outline)
                StatusPermohonan.DIPLOTTING -> Pair(R.color.card_success, R.color.success)
            }
            binding.chipStatus.backgroundTintList = ContextCompat.getColorStateList(context, bgColor)
            binding.chipStatus.setTextColor(ContextCompat.getColor(context, textColor))

            binding.root.setOnClickListener {
                onItemClick(permohonan)
            }
        }

        private fun formatInstantDate(instant: Instant): String {
            val local = instant.toLocalDateTime(TimeZone.currentSystemDefault())
            return "%02d/%02d/%04d".format(local.dayOfMonth, local.monthNumber, local.year)
        }
    }
}
