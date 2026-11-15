
package com.example.hydratrack

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.example.hydratrack.ui.auth.AuthUiState
import com.example.hydratrack.ui.auth.AuthViewModel
import com.example.hydratrack.ui.auth.LoginFragment
import com.example.hydratrack.ui.auth.RegisterFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity(),
    LoginFragment.Callbacks,
    RegisterFragment.Callbacks {

    private lateinit var authViewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        authViewModel = ViewModelProvider(this)[AuthViewModel::class.java]

        observeAuthState()

        if (savedInstanceState == null) {
            authViewModel.checkSession()
        }
    }

    private fun observeAuthState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                authViewModel.authState.collect { state ->
                    when (state) {
                        is AuthUiState.Success -> {
                            Toast.makeText(this@MainActivity, "Connecté avec succès (${state.name})", Toast.LENGTH_LONG).show()
                            authViewModel.resetState()
                            showLoginAsRoot()
                        }

                        is AuthUiState.Idle -> {
                            val current =
                                supportFragmentManager.findFragmentById(
                                    R.id.fragmentContainer
                                )

                            if (current == null) {
                                showLoginAsRoot()
                            }
                        }

                        is AuthUiState.Loading -> {
                            // Vérification de la session en cours.
                        }

                        is AuthUiState.Error -> {
                            authViewModel.resetState()
                            showLoginAsRoot()
                        }
                    }
                }
            }
        }
    }

    // ---------- LoginFragment.Callbacks ----------

    override fun onLoginSuccess(result: AuthUiState.Success) {
        Toast.makeText(this, "Connexion réussie ! Bienvenue ${result.name}", Toast.LENGTH_LONG).show()
        authViewModel.resetState()
        showLoginAsRoot()
    }

    override fun onSignUpClicked() {
        val current =
            supportFragmentManager.findFragmentById(R.id.fragmentContainer)

        if (current is RegisterFragment) return

        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.fragmentContainer, RegisterFragment())
            .addToBackStack(null)
            .commit()
    }

    override fun onForgotPasswordClicked() {
        // Écran de récupération du mot de passe prévu ultérieurement.
    }

    // ---------- RegisterFragment.Callbacks ----------

    override fun onRegisterSuccess(result: AuthUiState.Success) {
        returnToLogin()
    }

    override fun onLoginClicked() {
        returnToLogin()
    }

    // ---------- Navigation interne ----------

    private fun returnToLogin() {
        val current =
            supportFragmentManager.findFragmentById(R.id.fragmentContainer)

        if (current is LoginFragment) return

        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack()
        } else {
            showLoginAsRoot()
        }
    }

    private fun showLoginAsRoot() {
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.fragmentContainer, LoginFragment())
            .commit()
    }
}
