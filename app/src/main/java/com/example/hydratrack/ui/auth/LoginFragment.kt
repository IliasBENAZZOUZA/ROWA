package com.example.hydratrack.ui.auth

import android.os.Bundle
import android.os.SystemClock
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.hydratrack.R
import com.example.hydratrack.databinding.FragmentLoginBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import android.content.pm.ApplicationInfo

@AndroidEntryPoint
class LoginFragment : Fragment() {

    // Callbacks de navigation
    interface Callbacks {
        fun onLoginSuccess(result: AuthUiState.Success)
        fun onSignUpClicked()
        fun onForgotPasswordClicked()
    }

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private var logoTapCount = 0
    private var lastLogoTapTime = 0L

    private val viewModel: AuthViewModel by lazy {
        ViewModelProvider(this)[AuthViewModel::class.java]
    }

    private val callbacks: Callbacks?
        get() = (parentFragment as? Callbacks)
            ?: (activity as? Callbacks)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupListeners()
        setupAccountCreatedResultListener()
        observeAuthState()
    }

    private fun setupAccountCreatedResultListener() {
        parentFragmentManager.setFragmentResultListener(
            REQUEST_KEY_REGISTERED,
            viewLifecycleOwner
        ) { _, result ->

            val email = result.getString(KEY_EMAIL).orEmpty()

            if (email.isNotBlank()) {
                binding.etEmail.setText(email)
                binding.etPassword.text.clear()
                binding.etPassword.requestFocus()

                Toast.makeText(
                    requireContext(),
                    MESSAGE_ACCOUNT_CREATED,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun setupListeners() {

        binding.btnLogin.setOnClickListener {
            attemptLogin()
        }

        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }

        binding.ivLogo.setOnClickListener {
            handleLogoTap()
        }

        binding.ivTogglePassword.setOnClickListener {
            togglePasswordVisibility(
                binding.etPassword,
                binding.ivTogglePassword
            )
        }

        binding.tvSignUp.setOnClickListener {
            callbacks?.onSignUpClicked()
        }

        binding.tvForgotPassword.setOnClickListener {
            callbacks?.onForgotPasswordClicked()
        }
    }

    private fun onAccountCreated(email: String) {
        val currentBinding = _binding ?: return

        currentBinding.etEmail.setText(email)
        currentBinding.etPassword.text.clear()
        currentBinding.etPassword.requestFocus()

        Toast.makeText(
            requireContext(),
            MESSAGE_ACCOUNT_CREATED,
            Toast.LENGTH_LONG
        ).show()
    }

    // Affiche ou masque le mot de passe
    private fun togglePasswordVisibility(
        editText: EditText,
        toggleIcon: ImageView
    ) {
        val length = editText.text.length

        val start = editText.selectionStart.coerceIn(0, length)
        val end = editText.selectionEnd.coerceIn(0, length)

        val isHidden =
            editText.transformationMethod is PasswordTransformationMethod

        editText.transformationMethod =
            if (isHidden) {
                HideReturnsTransformationMethod.getInstance()
            } else {
                PasswordTransformationMethod.getInstance()
            }

        editText.setSelection(start, end)
        editText.invalidate()
    }

    // Connexion Demo après 3 clics sur le logo
    private fun handleLogoTap() {

        // Activer les 3 clics uniquement en mode Debug
        val isDebugMode =
            (requireContext().applicationInfo.flags and
                    ApplicationInfo.FLAG_DEBUGGABLE) != 0

        if (!isDebugMode) return

        val currentTime = SystemClock.elapsedRealtime()

        if (currentTime - lastLogoTapTime > 1500L) {
            logoTapCount = 0
        }

        lastLogoTapTime = currentTime
        logoTapCount++

        if (logoTapCount == 3) {

            logoTapCount = 0

            binding.etEmail.setText(DEMO_EMAIL)
            binding.etPassword.setText(DEMO_PASSWORD)

            viewModel.login(DEMO_EMAIL, DEMO_PASSWORD)
        }
    }

    private fun attemptLogin() {

        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()

        if (email.isEmpty()) {
            binding.etEmail.error = ERROR_EMAIL_REQUIRED
            binding.etEmail.requestFocus()
            return
        }

        if (password.isEmpty()) {
            binding.etPassword.error = ERROR_PASSWORD_REQUIRED
            binding.etPassword.requestFocus()
            return
        }

        viewModel.login(email, password)
    }

    private fun observeAuthState() {

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                viewModel.authState.collect { state ->
                    renderState(state)
                }
            }
        }
    }

    private fun renderState(state: AuthUiState) {

        when (state) {

            is AuthUiState.Idle -> {
                setLoading(false)
            }

            is AuthUiState.Loading -> {
                setLoading(true)
            }

            is AuthUiState.Success -> {
                setLoading(false)
                callbacks?.onLoginSuccess(state)
                viewModel.resetState()
            }

            is AuthUiState.Error -> {
                setLoading(false)

                Toast.makeText(
                    requireContext(),
                    state.message,
                    Toast.LENGTH_LONG
                ).show()

                viewModel.resetState()
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {

        binding.btnLogin.isEnabled = !isLoading
        binding.btnLogin.alpha = if (isLoading) 0.6f else 1f

        binding.etEmail.isEnabled = !isLoading
        binding.etPassword.isEnabled = !isLoading
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {

        // Demo credentials (Debug uniquement)
        const val DEMO_EMAIL = "demo@hydratrack.com"
        const val DEMO_PASSWORD = "Demo123!"

        // Clés partagées avec RegisterFragment
        const val REQUEST_KEY_REGISTERED = "registered_account"
        const val KEY_EMAIL = "email"

        private const val ERROR_EMAIL_REQUIRED = "Email is required"
        private const val ERROR_PASSWORD_REQUIRED = "Password is required"
        private const val MESSAGE_ACCOUNT_CREATED =
            "Account created. Please log in."
    }
}

