package com.aplikasikp.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.messaging.FirebaseMessaging
import com.aplikasikp.ui.main.BottomNavViewModel
import com.aplikasikp.ui.auth.*
import com.aplikasikp.ui.mahasiswa.dashboard.*
import com.aplikasikp.ui.mahasiswa.detail_pengajuan.*
import com.aplikasikp.ui.mahasiswa.detail_riwayat.*
import com.aplikasikp.ui.mahasiswa.pendaftaran_kp.*
import com.aplikasikp.ui.mahasiswa.riwayat_permohonan.*
import com.aplikasikp.ui.mahasiswa.status_pendaftaran.*
import com.aplikasikp.ui.mahasiswa.upload_berkas_pengganti.*
import com.aplikasikp.ui.tendik.antrean_verifikasi.*
import com.aplikasikp.ui.tendik.dashboard.*
import com.aplikasikp.ui.tendik.detail_verifikasi.*
import com.aplikasikp.ui.tendik.detail_verifikasi_lanjutan.*
import com.aplikasikp.ui.tendik.riwayat_tendik.*
import com.aplikasikp.ui.koordinator.daftar_permohonan_sah.*
import com.aplikasikp.ui.koordinator.dashboard.*
import com.aplikasikp.ui.koordinator.detail_plotting.*
import com.aplikasikp.ui.koordinator.plotting_dosbing.*
import com.aplikasikp.ui.koordinator.riwayat_koordinator.*
import com.aplikasikp.ui.admin.*
import com.aplikasikp.ui.admin.dashboard.*
import com.aplikasikp.ui.admin.list_akun_mahasiswa.*
import com.aplikasikp.ui.admin.list_dosen.*
import com.aplikasikp.ui.admin.edit_dosen.*
import com.aplikasikp.ui.admin.edit_mahasiswa.*
import com.aplikasikp.ui.admin.tambah_dosen.*
import com.aplikasikp.ui.admin.tambah_mahasiswa.*
import com.aplikasikp.ui.admin.tambah_tendik.*
import com.aplikasikp.ui.profil.ProfilViewModel
import com.aplikasikp.ui.notifikasi.NotifikasiViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val appModule = module {

    single { FirebaseAuth.getInstance() }
    single { FirebaseFirestore.getInstance() }
    single { FirebaseStorage.getInstance() }
    single { FirebaseMessaging.getInstance() }

    factoryOf(::SubmitPendaftaranKPUseCase)



    viewModelOf(::BottomNavViewModel)
    viewModelOf(::ProfilViewModel)
    viewModelOf(::NotifikasiViewModel)

    viewModelOf(::LoginViewModel)
    viewModelOf(::LupaKataSandiViewModel)
    viewModelOf(::GantiKataSandiViewModel)

    viewModelOf(::DashboardMahasiswaViewModel)
    viewModelOf(::PendaftaranKPViewModel)
    viewModelOf(::StatusPendaftaranViewModel)
    viewModelOf(::RiwayatPermohonanViewModel)
    viewModelOf(::DetailPengajuanViewModel)
    viewModelOf(::UploadBerkasPenggantiViewModel)
    viewModelOf(::DetailRiwayatMahasiswaViewModel)

    viewModelOf(::DashboardTendikViewModel)
    viewModelOf(::AntreanVerifikasiViewModel)
    viewModelOf(::RiwayatTendikViewModel)
    viewModelOf(::DetailVerifikasiViewModel)
    viewModelOf(::DetailVerifikasiLanjutanViewModel)

    viewModelOf(::DashboardKoordinatorViewModel)
    viewModelOf(::DaftarPermohonanSahViewModel)
    viewModelOf(::RiwayatKoordinatorViewModel)
    viewModelOf(::PlottingDosbingViewModel)
    viewModelOf(::DetailPlottingViewModel)

    viewModelOf(::DashboardAdminViewModel)
    viewModelOf(::ListAkunMahasiswaViewModel)
    viewModelOf(::ListDosenViewModel)
    viewModelOf(::TambahMahasiswaViewModel)
    viewModelOf(::TambahDosenViewModel)
    viewModelOf(::TambahTendikViewModel)
    viewModelOf(::EditMahasiswaViewModel)
    viewModelOf(::EditDosenViewModel)
}
