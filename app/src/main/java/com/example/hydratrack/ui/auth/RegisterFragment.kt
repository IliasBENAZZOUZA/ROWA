
package com.example.hydratrack.ui.auth

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.hydratrack.R
import com.example.hydratrack.databinding.FragmentRegisterBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

@AndroidEntryPoint
class RegisterFragment : Fragment() {

    interface Callbacks {
        fun onRegisterSuccess(result: AuthUiState.Success)
        fun onLoginClicked()
    }

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    private var registeredEmail: String? = null

    private var selectedBirthDate: String? = null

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
        _binding = FragmentRegisterBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        setupListeners()
        observeAuthState()
    }

    private fun setupListeners() {

        binding.btnRegister.setOnClickListener {
            attemptRegister()
        }

        binding.etConfirmPassword.setOnEditorActionListener {
                _, actionId, _ ->

            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegister()
                true
            } else {
                false
            }
        }

        binding.ivTogglePassword.setOnClickListener {
            togglePasswordVisibility(
                binding.etPassword,
                binding.ivTogglePassword
            )
        }

        binding.ivToggleConfirmPassword.setOnClickListener {
            togglePasswordVisibility(
                binding.etConfirmPassword,
                binding.ivToggleConfirmPassword
            )
        }

        binding.tvLogin.setOnClickListener {
            callbacks?.onLoginClicked()
        }

        binding.tvBirthDate.setOnClickListener {
            showDatePicker()
        }
    }

    private fun showDatePicker() {

        val today = Calendar.getInstance()

        // تاريخ آخر مسموح به: قبل إكمال 18 سنة بيوم واحد
        val maxDate = Calendar.getInstance().apply {
            add(Calendar.YEAR, -18)
            add(Calendar.DAY_OF_YEAR, -1)
        }

        val initialDate = selectedBirthDate?.split("-")

        val year = initialDate?.getOrNull(0)?.toIntOrNull()
            ?: maxDate.get(Calendar.YEAR)

        val month = initialDate?.getOrNull(1)?.toIntOrNull()?.minus(1)
            ?: maxDate.get(Calendar.MONTH)

        val day = initialDate?.getOrNull(2)?.toIntOrNull()
            ?: maxDate.get(Calendar.DAY_OF_MONTH)

        val datePicker = DatePickerDialog(
            requireContext(),
            { _, selectedYear, selectedMonth, selectedDay ->

                selectedBirthDate = String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    selectedYear,
                    selectedMonth + 1,
                    selectedDay
                )

                binding.tvBirthDate.text = String.format(
                    Locale.getDefault(),
                    "%02d/%02d/%04d",
                    selectedDay,
                    selectedMonth + 1,
                    selectedYear
                )

                binding.tvBirthDate.setTextColor(
                    resources.getColor(
                        R.color.hydra_text_primary,
                        requireContext().theme
                    )
                )
            },
            year,
            month,
            day
        )

        datePicker.datePicker.maxDate = maxDate.timeInMillis
        datePicker.show()
    }

    private fun togglePasswordVisibility(
        editText: EditText,
        toggleIcon: ImageView
    ) {
        val length = editText.text.length
        val start = editText.selectionStart.coerceIn(0, length)
        val end = editText.selectionEnd.coerceIn(0, length)

        val isHidden =
            editText.transformationMethod is PasswordTransformationMethod

        if (isHidden) {
            editText.transformationMethod =
                HideReturnsTransformationMethod.getInstance()

            toggleIcon.setImageResource(R.drawable.ic_visibility)
        } else {
            editText.transformationMethod =
                PasswordTransformationMethod.getInstance()

            toggleIcon.setImageResource(R.drawable.ic_visibility_off)
        }

        editText.setSelection(start, end)
    }

    private fun attemptRegister() {

        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val confirmPassword =
            binding.etConfirmPassword.text.toString()

        if (name.isEmpty()) {
            binding.etName.error = ERROR_NAME_REQUIRED
            binding.etName.requestFocus()
            return
        }

        if (email.isEmpty()) {
            binding.etEmail.error = ERROR_EMAIL_REQUIRED
            binding.etEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.error = ERROR_EMAIL_INVALID
            binding.etEmail.requestFocus()
            return
        }

        if (selectedBirthDate == null) {
            Toast.makeText(
                requireContext(),
                ERROR_BIRTHDATE_REQUIRED,
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (password.isEmpty()) {
            binding.etPassword.error = ERROR_PASSWORD_REQUIRED
            binding.etPassword.requestFocus()
            return
        }

        if (confirmPassword.isEmpty()) {
            binding.etConfirmPassword.error = ERROR_CONFIRM_REQUIRED
            binding.etConfirmPassword.requestFocus()
            return
        }

        if (password != confirmPassword) {
            binding.etConfirmPassword.error =
                ERROR_PASSWORDS_MISMATCH
            binding.etConfirmPassword.requestFocus()
            return
        }

        registeredEmail = email

        viewModel.register(
            name = name,
            email = email,
            password = password,
            birthDate = selectedBirthDate!!
        )
    }

    private fun observeAuthState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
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

                registeredEmail?.let { email ->
                    parentFragmentManager.setFragmentResult(
                        LoginFragment.REQUEST_KEY_REGISTERED,
                        bundleOf(
                            LoginFragment.KEY_EMAIL to email
                        )
                    )
                }

                callbacks?.onRegisterSuccess(state)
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

        binding.btnRegister.isEnabled = !isLoading
        binding.btnRegister.alpha =
            if (isLoading) 0.6f else 1f

        binding.etName.isEnabled = !isLoading
        binding.etEmail.isEnabled = !isLoading
        binding.etPassword.isEnabled = !isLoading
        binding.etConfirmPassword.isEnabled = !isLoading
        binding.tvBirthDate.isEnabled = !isLoading
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        const val ERROR_NAME_REQUIRED = "Full name is required"
        const val ERROR_EMAIL_REQUIRED = "Email is required"
        const val ERROR_EMAIL_INVALID =
            "Enter a valid email address"
        const val ERROR_PASSWORD_REQUIRED = "Password is required"
        const val ERROR_CONFIRM_REQUIRED =
            "Please confirm your password"
        const val ERROR_PASSWORDS_MISMATCH =
            "Passwords do not match"
        const val ERROR_BIRTHDATE_REQUIRED =
            "Please select your date of birth"
    }
}
