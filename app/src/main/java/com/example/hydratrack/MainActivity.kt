package com.example.hydratrack

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.hydratrack.data.session.SessionManager
import com.example.hydratrack.databinding.ActivityMainBinding
import com.example.hydratrack.ui.auth.AuthUiState
import com.example.hydratrack.ui.auth.AuthViewModel
import com.example.hydratrack.ui.auth.LoginFragment
import com.example.hydratrack.ui.auth.RegisterFragment
import com.example.hydratrack.ui.dashboard.DashboardFragment
import com.example.hydratrack.ui.main.PlaceholderDestinationFragment
import com.example.hydratrack.ui.onboarding.OnboardingFragment
import com.example.hydratrack.ui.splash.SplashFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity(),
    SplashFragment.Callbacks,
    OnboardingFragment.Callbacks,
    LoginFragment.Callbacks,
    RegisterFragment.Callbacks,
    DashboardFragment.Callbacks {

    @Inject
    lateinit var sessionManager: SessionManager

    private lateinit var binding: ActivityMainBinding
    private lateinit var authViewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        setupBottomNavigation()

        authViewModel = ViewModelProvider(this)[AuthViewModel::class.java]

        observeAuthState()

        if (savedInstanceState == null) {
            showSplashAsRoot()
        } else {
            syncBottomNavVisibility()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // TODO Agent 3 : gérer ici les éventuels extras d'une notification de rappel d'hydratation.
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dashboard -> {
                    val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
                    if (current !is DashboardFragment) {
                        replaceRootFragment(DashboardFragment(), showBottomNav = true)
                    }
                    true
                }

                R.id.nav_goals -> {
                    // TODO Agent 2 : remplacer par GoalsFragment() (package com.example.hydratrack.ui.goals)
                    replaceRootFragment(
                        PlaceholderDestinationFragment.newInstance(
                            title = "Objectifs",
                            subtitle = "Module Goals prêt pour l'intégration (Agent 2)"
                        ),
                        showBottomNav = true
                    )
                    true
                }

                R.id.nav_tips -> {
                    // TODO Agent 2 : remplacer par TipsFragment() (package com.example.hydratrack.ui.tips)
                    replaceRootFragment(
                        PlaceholderDestinationFragment.newInstance(
                            title = "Conseils",
                            subtitle = "Module Tips prêt pour l'intégration (Agent 2)"
                        ),
                        showBottomNav = true
                    )
                    true
                }

                R.id.nav_account -> {
                    // TODO Agent 2 : remplacer par AccountFragment() (package com.example.hydratrack.ui.acount)
                    replaceRootFragment(
                        PlaceholderDestinationFragment.newInstance(
                            title = "Compte",
                            subtitle = "Module Account prêt pour l'intégration (Agent 2)"
                        ),
                        showBottomNav = true
                    )
                    true
                }

                else -> false
            }
        }

        binding.bottomNavigation.setOnItemReselectedListener {
            // Évite de recréer le fragment actif lors d'un nouvel appui sur le même onglet.
        }
    }

    private fun observeAuthState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                authViewModel.authState.collect { state ->
                    val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)

                    when (state) {
                        is AuthUiState.Success -> {
                            if (current is LoginFragment) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Connecté avec succès (${state.name})",
                                    Toast.LENGTH_LONG
                                ).show()
                                authViewModel.resetState()
                                showDashboardAsRoot()
                            }
                        }

                        is AuthUiState.Idle -> {
                            // Le routage initial est géré par SplashFragment.
                        }

                        is AuthUiState.Loading -> {
                            // Vérification de la session en cours.
                        }

                        is AuthUiState.Error -> {
                            if (current is LoginFragment) {
                                authViewModel.resetState()
                            }
                        }
                    }
                }
            }
        }
    }

    // ---------- SplashFragment.Callbacks ----------

    override fun onNavigateToOnboarding() {
        showOnboardingAsRoot()
    }

    override fun onNavigateToLogin() {
        showLoginAsRoot()
    }

    override fun onNavigateToDashboard() {
        showDashboardAsRoot()
    }

    // ---------- OnboardingFragment.Callbacks ----------

    override fun onOnboardingCompleted() {
        if (sessionManager.isLoggedIn() && sessionManager.getUserId() > 0) {
            showDashboardAsRoot()
        } else {
            showLoginAsRoot()
        }
    }

    // ---------- LoginFragment.Callbacks ----------

    override fun onLoginSuccess(result: AuthUiState.Success) {
        Toast.makeText(
            this,
            "Connexion réussie ! Bienvenue ${result.name}",
            Toast.LENGTH_LONG
        ).show()
        authViewModel.resetState()
        showDashboardAsRoot()
    }

    override fun onSignUpClicked() {
        val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        if (current is RegisterFragment) return

        binding.bottomNavigation.visibility = View.GONE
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

    // ---------- DashboardFragment.Callbacks ----------

    override fun onAddWaterIntakeClicked() {
        // TODO Agent 2 : ouvrir l'écran ou la boîte de dialogue d'ajout de consommation d'eau.
        Toast.makeText(
            this,
            "Ajout de consommation prévu dans le module dédié (Agent 2)",
            Toast.LENGTH_SHORT
        ).show()
    }

    // ---------- Point d'intégration déconnexion (Agent 2 - Account) ----------

    fun navigateToAuthAfterLogout() {
        authViewModel.logout()
        showLoginAsRoot()
    }

    // ---------- Navigation interne ----------

    private fun returnToLogin() {
        val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        if (current is LoginFragment) return

        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack()
        } else {
            showLoginAsRoot()
        }
    }

    private fun showSplashAsRoot() {
        replaceRootFragment(SplashFragment(), showBottomNav = false)
    }

    private fun showOnboardingAsRoot() {
        replaceRootFragment(OnboardingFragment(), showBottomNav = false)
    }

    private fun showLoginAsRoot() {
        replaceRootFragment(LoginFragment(), showBottomNav = false)
    }

    private fun showDashboardAsRoot() {
        binding.bottomNavigation.visibility = View.VISIBLE
        if (binding.bottomNavigation.selectedItemId != R.id.nav_dashboard) {
            binding.bottomNavigation.selectedItemId = R.id.nav_dashboard
        } else {
            val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
            if (current !is DashboardFragment) {
                replaceRootFragment(DashboardFragment(), showBottomNav = true)
            }
        }
    }

    private fun replaceRootFragment(fragment: Fragment, showBottomNav: Boolean) {
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        }
        binding.bottomNavigation.visibility = if (showBottomNav) View.VISIBLE else View.GONE
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    private fun syncBottomNavVisibility() {
        val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        val shouldShow = current is DashboardFragment || current is PlaceholderDestinationFragment
        binding.bottomNavigation.visibility = if (shouldShow) View.VISIBLE else View.GONE
    }
}
