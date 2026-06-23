package com.aplikasikp.ui.mahasiswa.status_pendaftaran

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.databinding.ItemRiwayatPermohonanBinding
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.model.enums.StatusPermohonan

class StatusPendaftaranRiwayatAdapter(
    private val onItemClick: (PermohonanKP) -> Unit
) : RecyclerView.Adapter<StatusPendaftaranRiwayatAdapter.ViewHolder>() {

    private var items = emptyList<PermohonanKP>()

    fun submitList(newList: List<PermohonanKP>) {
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
        val binding = ItemRiwayatPermohonanBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(
        private val binding: ItemRiwayatPermohonanBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(permohonan: PermohonanKP) {
            binding.textMitraName.text = permohonan.namaMitra
            binding.textJenisKp.text = "Jenis: ${when (permohonan.jenis) {
                JenisKP.REGULER -> "Reguler"
                JenisKP.KONVERSI -> "Konversi"
            }}"
            binding.textPeriodeKp.text = "Periode: ${formatPeriode(permohonan.periode)}"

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

        private fun formatPeriode(periode: com.aplikasikp.domain.model.PeriodeKP): String {
            fun pad(n: Int) = n.toString().padStart(2, '0')
            val mulaiStr = "${pad(periode.mulai.dayOfMonth)}/${pad(periode.mulai.monthNumber)}/${periode.mulai.year}"
            val selesaiStr = "${pad(periode.selesai.dayOfMonth)}/${pad(periode.selesai.monthNumber)}/${periode.selesai.year}"
            return "$mulaiStr - $selesaiStr"
        }
    }
}
