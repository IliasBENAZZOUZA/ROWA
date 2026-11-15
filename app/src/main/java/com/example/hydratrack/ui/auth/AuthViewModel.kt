
package com.example.hydratrack.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hydratrack.domain.model.UserEntity
import com.example.hydratrack.domain.repository.UserRepository
import com.example.hydratrack.util.PasswordHasher
import com.example.hydratrack.data.session.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

sealed class AuthUiState {
    object Idle : AuthUiState()
    object Loading : AuthUiState()

    data class Success(
        val userId: Int,
        val name: String
    ) : AuthUiState()

    data class Error(
        val message: String
    ) : AuthUiState()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _authState =
        MutableStateFlow<AuthUiState>(AuthUiState.Idle)

    val authState = _authState.asStateFlow()

    fun register(
        name: String,
        email: String,
        password: String,
        birthDate: String = ""
    ) {
        if (
            name.isBlank() ||
            email.isBlank() ||
            password.isBlank() ||
            birthDate.isBlank()
        ) {
            _authState.value =
                AuthUiState.Error("All fields are required")
            return
        }

        if (!isOlderThan18(birthDate)) {
            _authState.value =
                AuthUiState.Error("You must be older than 18 years old to create an account.")
            return
        }

        viewModelScope.launch {
            _authState.value = AuthUiState.Loading

            try {
                val normalizedEmail = email.trim().lowercase()

                val existingUser = withContext(Dispatchers.IO) {
                    userRepository.getUserByEmail(normalizedEmail)
                }

                if (existingUser != null) {
                    _authState.value =
                        AuthUiState.Error("Email already exists")
                    return@launch
                }

                val passwordHash = withContext(Dispatchers.Default) {
                    PasswordHasher.hash(password)
                }

                val newUser = UserEntity(
                    name = name.trim(),
                    email = normalizedEmail,
                    passwordHash = passwordHash,
                    birthDate = birthDate
                )

                withContext(Dispatchers.IO) {
                    userRepository.insertUser(newUser)
                }

                val savedUser = withContext(Dispatchers.IO) {
                    userRepository.getUserByEmail(normalizedEmail)
                }

                if (savedUser != null) {
                    sessionManager.saveSession(savedUser.id)

                    _authState.value = AuthUiState.Success(
                        userId = savedUser.id,
                        name = savedUser.name
                    )
                } else {
                    _authState.value =
                        AuthUiState.Error("Registration failed")
                }

            } catch (e: Exception) {
                _authState.value =
                    AuthUiState.Error("An unexpected error occurred")
            }
        }
    }

    private fun isOlderThan18(birthDate: String): Boolean {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        formatter.isLenient = false

        val position = ParsePosition(0)
        val parsedDate = formatter.parse(birthDate, position)

        if (parsedDate == null || position.index != birthDate.length) {
            return false
        }

        val birthCalendar = Calendar.getInstance().apply {
            time = parsedDate
        }

        val eighteenYearsAgo = Calendar.getInstance().apply {
            add(Calendar.YEAR, -18)
        }

        return birthCalendar.before(eighteenYearsAgo)
    }

    fun login(
        email: String,
        password: String
    ) {
        if (email.isBlank() || password.isBlank()) {
            _authState.value =
                AuthUiState.Error("Email and password are required")
            return
        }

        viewModelScope.launch {
            _authState.value = AuthUiState.Loading

            try {
                val user = withContext(Dispatchers.IO) {
                    userRepository.getUserByEmail(email.trim().lowercase())
                }

                if (user == null) {
                    _authState.value =
                        AuthUiState.Error("Invalid email or password")
                    return@launch
                }

                val isPasswordValid = withContext(Dispatchers.Default) {
                    PasswordHasher.verify(password, user.passwordHash)
                }

                if (isPasswordValid) {
                    sessionManager.saveSession(user.id)

                    _authState.value = AuthUiState.Success(
                        userId = user.id,
                        name = user.name
                    )
                } else {
                    _authState.value =
                        AuthUiState.Error("Invalid email or password")
                }

            } catch (e: Exception) {
                _authState.value =
                    AuthUiState.Error("An unexpected error occurred")
            }
        }
    }

    fun resetState() {
        _authState.value = AuthUiState.Idle
    }

    fun checkSession() {
        viewModelScope.launch {
            _authState.value = AuthUiState.Loading

            try {
                if (!sessionManager.isLoggedIn()) {
                    _authState.value = AuthUiState.Idle
                    return@launch
                }

                val userId = sessionManager.getUserId()

                val user = withContext(Dispatchers.IO) {
                    userRepository.getUserById(userId)
                }

                if (user != null) {
                    _authState.value = AuthUiState.Success(
                        userId = user.id,
                        name = user.name
                    )
                } else {
                    sessionManager.clearSession()
                    _authState.value = AuthUiState.Idle
                }

            } catch (e: Exception) {
                _authState.value =
                    AuthUiState.Error("Unable to check session")
            }
        }
    }

    fun logout() {
        sessionManager.clearSession()
        _authState.value = AuthUiState.Idle
    }
}
