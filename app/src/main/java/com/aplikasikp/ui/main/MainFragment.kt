package com.aplikasikp.ui.main

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aplikasikp.R
import com.aplikasikp.ui.main.BottomNavViewModel
import com.aplikasikp.databinding.FragmentMainBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.admin.dashboard.DashboardAdminFragment
import com.aplikasikp.ui.admin.list_dosen.ListDosenFragment
import com.aplikasikp.ui.admin.list_akun_mahasiswa.ListAkunMahasiswaFragment
import com.aplikasikp.ui.profil.ProfilFragment


import com.aplikasikp.ui.mahasiswa.dashboard.DashboardMahasiswaFragment
import com.aplikasikp.ui.mahasiswa.pendaftaran_kp.PendaftaranKPFragment
import com.aplikasikp.ui.mahasiswa.status_pendaftaran.StatusPendaftaranFragment
import com.aplikasikp.ui.tendik.antrean_verifikasi.AntreanVerifikasiFragment
import com.aplikasikp.ui.tendik.dashboard.DashboardTendikFragment
import com.aplikasikp.ui.tendik.riwayat_tendik.RiwayatTendikFragment
import com.aplikasikp.ui.koordinator.dashboard.DashboardKoordinatorFragment
import com.aplikasikp.ui.koordinator.daftar_permohonan_sah.DaftarPermohonanSahFragment
import com.aplikasikp.ui.koordinator.riwayat_koordinator.RiwayatKoordinatorFragment
import com.aplikasikp.domain.model.enums.Role
import kotlinx.coroutines.launch

class MainFragment : BaseFragment<FragmentMainBinding>(FragmentMainBinding::inflate) {

    private val bottomNavViewModel: BottomNavViewModel by activityViewModel()
    private var currentRole: Role? = null
    private var currentMenuRes: Int? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            val currentFragment = childFragmentManager.findFragmentById(R.id.main_fragment_host)
            val isSameTab = when (item.itemId) {
                R.id.dashboard_mahasiswa -> currentFragment is DashboardMahasiswaFragment
                R.id.pendaftaran_kp -> currentFragment is PendaftaranKPFragment
                R.id.status_pendaftaran -> currentFragment is StatusPendaftaranFragment
                R.id.dashboard_tendik -> currentFragment is DashboardTendikFragment
                R.id.riwayat_tendik -> currentFragment is RiwayatTendikFragment
                R.id.antrean_verifikasi -> currentFragment is AntreanVerifikasiFragment
                R.id.dashboard_koordinator -> currentFragment is DashboardKoordinatorFragment
                R.id.daftar_permohonan_sah -> currentFragment is DaftarPermohonanSahFragment
                R.id.riwayat_koordinator -> currentFragment is RiwayatKoordinatorFragment
                R.id.dashboard_admin -> currentFragment is DashboardAdminFragment
                R.id.list_akun_mahasiswa -> currentFragment is ListAkunMahasiswaFragment
                R.id.list_dosen -> currentFragment is ListDosenFragment
                R.id.profil -> currentFragment is ProfilFragment
                else -> false
            }

            if (isSameTab) {
                return@setOnItemSelectedListener true
            }

            val fragment = getFragmentForTab(item.itemId)
            if (fragment != null) {
                childFragmentManager.beginTransaction()
                    .replace(R.id.main_fragment_host, fragment)
                    .commit()
                if (bottomNavViewModel.selectedTab.value != item.itemId) {
                    bottomNavViewModel.selectTab(item.itemId)
                }
                true
            } else false
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                bottomNavViewModel.userRole.collect { role ->
                    if (role != null && role != currentRole) {
                        currentRole = role
                        setupMenuForRole(role)
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                bottomNavViewModel.selectedTab.collect { tabId ->
                    if (tabId != null && binding.bottomNavigation.selectedItemId != tabId) {
                        binding.bottomNavigation.selectedItemId = tabId
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        currentRole = null
        currentMenuRes = null
    }

    private fun setupMenuForRole(role: Role) {
        val menuRes = when (role) {
            Role.MAHASISWA    -> R.menu.menu_mahasiswa
            Role.TENDIK       -> R.menu.menu_tendik
            Role.KOORDINATOR  -> R.menu.menu_koordinator
            Role.ADMIN        -> R.menu.menu_admin
            else              -> null
        }
        if (menuRes != null && currentMenuRes != menuRes) {
            binding.bottomNavigation.menu.clear()
            binding.bottomNavigation.inflateMenu(menuRes)
            currentMenuRes = menuRes

            val savedTab = bottomNavViewModel.selectedTab.value
            if (savedTab != null) {
                binding.bottomNavigation.selectedItemId = savedTab
            } else {
                val defaultItemId = when (role) {
                    Role.MAHASISWA    -> R.id.dashboard_mahasiswa
                    Role.TENDIK       -> R.id.dashboard_tendik
                    Role.KOORDINATOR  -> R.id.dashboard_koordinator
                    Role.ADMIN        -> R.id.dashboard_admin
                    else              -> null
                }
                defaultItemId?.let {
                    binding.bottomNavigation.selectedItemId = it
                    bottomNavViewModel.selectTab(it)
                }
            }
        }
    }

    private fun getFragmentForTab(itemId: Int): Fragment? = when (itemId) {
        R.id.dashboard_mahasiswa   -> DashboardMahasiswaFragment()
        R.id.pendaftaran_kp        -> PendaftaranKPFragment()
        R.id.status_pendaftaran    -> StatusPendaftaranFragment()
        R.id.dashboard_tendik      -> DashboardTendikFragment()
        R.id.riwayat_tendik        -> RiwayatTendikFragment()
        R.id.antrean_verifikasi    -> AntreanVerifikasiFragment()
        R.id.dashboard_koordinator -> DashboardKoordinatorFragment()
        R.id.daftar_permohonan_sah -> DaftarPermohonanSahFragment()
        R.id.riwayat_koordinator   -> RiwayatKoordinatorFragment()
        R.id.dashboard_admin       -> DashboardAdminFragment()
        R.id.list_akun_mahasiswa   -> ListAkunMahasiswaFragment()
        R.id.list_dosen            -> ListDosenFragment()
        R.id.profil                -> ProfilFragment()
        else                       -> null
    }
}
