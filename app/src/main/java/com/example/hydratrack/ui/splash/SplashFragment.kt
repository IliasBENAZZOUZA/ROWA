package com.example.hydratrack.ui.splash

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.hydratrack.data.session.SessionManager
import com.example.hydratrack.databinding.FragmentSplashBinding
import com.example.hydratrack.ui.auth.AuthUiState
import com.example.hydratrack.ui.auth.AuthViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SplashFragment : Fragment() {

    interface Callbacks {
        fun onNavigateToOnboarding()
        fun onNavigateToLogin()
        fun onNavigateToDashboard()
    }

    @Inject
    lateinit var sessionManager: SessionManager

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!

    private lateinit var authViewModel: AuthViewModel
    private var callbacks: Callbacks? = null
    private var hasNavigated = false

    override fun onAttach(context: Context) {
        super.onAttach(context)
        callbacks = context as? Callbacks
    }

    override fun onDetach() {
        super.onDetach()
        callbacks = null
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authViewModel = ViewModelProvider(requireActivity())[AuthViewModel::class.java]

        if (savedInstanceState == null) {
            authViewModel.checkSession()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                if (hasNavigated) return@repeatOnLifecycle

                delay(SPLASH_DELAY_MS)
                val authState = authViewModel.authState.first { it !is AuthUiState.Loading }

                if (!isAdded || hasNavigated) return@repeatOnLifecycle
                hasNavigated = true

                when {
                    !sessionManager.isOnboardingCompleted() -> {
                        callbacks?.onNavigateToOnboarding()
                    }

                    authState is AuthUiState.Success -> {
                        authViewModel.resetState()
                        callbacks?.onNavigateToDashboard()
                    }

                    else -> {
                        authViewModel.resetState()
                        callbacks?.onNavigateToLogin()
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        const val SPLASH_DELAY_MS = 1200L
    }
}
