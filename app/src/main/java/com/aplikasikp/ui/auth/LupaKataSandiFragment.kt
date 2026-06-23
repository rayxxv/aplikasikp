package com.aplikasikp.ui.auth

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.aplikasikp.ui.auth.LupaKataSandiViewModel
import com.aplikasikp.databinding.FragmentLupaKataSandiBinding
import com.aplikasikp.ui.base.BaseFragment
import kotlinx.coroutines.launch

class LupaKataSandiFragment : BaseFragment<FragmentLupaKataSandiBinding>(FragmentLupaKataSandiBinding::inflate) {

    private val viewModel: LupaKataSandiViewModel by viewModel()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupInputListeners()
        setupClickListeners()
        observeUiState()
    }

    private fun setupInputListeners() {
        binding.edtEmail.doAfterTextChanged { text ->
            viewModel.onEmailChange(text.toString())
        }
    }

    private fun setupClickListeners() {
        binding.btnKirimReset.setOnClickListener {
            viewModel.onKirimClick()
        }

        binding.btnBackToLogin.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    if (state.isEmailSent) {
                        binding.layoutForm.visibility = View.GONE
                        binding.layoutSuccess.visibility = View.VISIBLE
                    } else {
                        binding.layoutForm.visibility = View.VISIBLE
                        binding.layoutSuccess.visibility = View.GONE

                        binding.btnKirimReset.isEnabled = state.email.isNotBlank() && !state.isLoading
                        binding.progressLoading.isVisible = state.isLoading
                        binding.btnKirimReset.isVisible = !state.isLoading

                        binding.tilEmail.error = state.errorMessage
                        binding.textError.isVisible = state.errorMessage != null
                        binding.textError.text = state.errorMessage ?: ""
                    }
                }
            }
        }
    }
}