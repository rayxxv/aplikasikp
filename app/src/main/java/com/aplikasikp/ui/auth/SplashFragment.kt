package com.aplikasikp.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.aplikasikp.R
import com.aplikasikp.domain.model.RoleDestination
import com.aplikasikp.domain.model.RoleRouter
import com.aplikasikp.domain.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.koin.android.ext.android.inject

class SplashFragment : Fragment(R.layout.fragment_splash) {

    private val authRepository: AuthRepository by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            delay(2000L)
            checkLoginState()
        }
    }

    private fun checkLoginState() {
        viewLifecycleOwner.lifecycleScope.launch {
            val currentUid = authRepository.getCurrentUserId()
            val user = if (currentUid != null) {
                try {
                    withTimeout(5000L) {
                        authRepository.currentUser
                            .filter { it != null }
                            .first()
                    }
                } catch (e: Exception) {
                    authRepository.signOut()
                    null
                }
            } else {
                null
            }

            val navOptions = NavOptions.Builder()
                .setPopUpTo(R.id.splash_fragment, true)
                .build()

            if (user != null) {
                val destination = RoleRouter.route(user)
                if (destination is RoleDestination.AccessDenied) {
                    authRepository.signOut()
                    Toast.makeText(requireContext(), "Akun Dosen tidak diizinkan masuk ke aplikasi ini", Toast.LENGTH_SHORT).show()
                    findNavController().navigate(R.id.action_splash_to_login, null, navOptions)
                } else {
                    findNavController().navigate(R.id.action_splash_to_mainFragment, null, navOptions)
                }
            } else {
                findNavController().navigate(R.id.action_splash_to_login, null, navOptions)
            }
        }
    }
}
