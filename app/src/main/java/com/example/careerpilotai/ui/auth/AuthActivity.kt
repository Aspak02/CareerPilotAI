package com.example.careerpilotai.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.careerpilotai.CareerPilotApp
import com.example.careerpilotai.MainActivity
import com.example.careerpilotai.R
import com.example.careerpilotai.data.local.AppPreferences
import com.example.careerpilotai.databinding.ActivityAuthBinding
import com.example.careerpilotai.databinding.DialogForgotPasswordBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding
    private lateinit var prefs: AppPreferences

    private val viewModel: AuthViewModel by viewModels {
        AuthViewModel.Factory((application as CareerPilotApp).authGateway)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val basePadding = resources.getDimensionPixelSize(R.dimen.cp_spacing_lg)
        ViewCompat.setOnApplyWindowInsetsListener(binding.authRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                bars.left + basePadding,
                bars.top + basePadding,
                bars.right + basePadding,
                bars.bottom + basePadding
            )
            insets
        }

        prefs = (application as CareerPilotApp).appPreferences
        setupListeners()
        observeState()
    }

    private fun setupListeners() {
        binding.authModeToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val mode = if (checkedId == R.id.btnModeRegister) AuthMode.REGISTER else AuthMode.SIGN_IN
            viewModel.setMode(mode)
        }

        binding.btnAuthSubmit.setOnClickListener { submitForm() }

        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE &&
                viewModel.uiState.value.mode == AuthMode.SIGN_IN
            ) {
                submitForm()
                true
            } else {
                false
            }
        }

        binding.etConfirmPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitForm()
                true
            } else {
                false
            }
        }

        binding.btnForgotPassword.setOnClickListener { showForgotPasswordDialog() }

        binding.btnPreviewGuest.setOnClickListener {
            prefs.signInPreview(
                name = getString(R.string.dashboard_guest_name),
                email = ""
            )
            openDashboard()
        }
    }

    private fun submitForm() {
        viewModel.submit(
            fullName = binding.etFullName.text?.toString().orEmpty(),
            email = binding.etEmail.text?.toString().orEmpty(),
            password = binding.etPassword.text?.toString().orEmpty(),
            confirmPassword = binding.etConfirmPassword.text?.toString().orEmpty()
        )
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.txtAuthEnvNotice.setText(
                        if (state.isFirebaseConfigured) {
                            R.string.banner_firebase_ready_notice
                        } else {
                            R.string.banner_preview_auth_notice
                        }
                    )

                    val isRegister = state.mode == AuthMode.REGISTER
                    binding.tilFullName.isVisible = isRegister
                    binding.tilConfirmPassword.isVisible = isRegister
                    binding.btnForgotPassword.isVisible = !isRegister

                    binding.txtAuthTitle.setText(
                        if (isRegister) R.string.auth_title_register else R.string.auth_title_sign_in
                    )
                    binding.txtAuthSubtitle.setText(
                        if (isRegister) R.string.auth_subtitle_register else R.string.auth_subtitle_sign_in
                    )
                    binding.btnAuthSubmit.setText(
                        if (isRegister) R.string.auth_action_register else R.string.auth_action_sign_in
                    )

                    binding.authLoadingBar.isVisible = state.isSubmitting
                    binding.btnAuthSubmit.isEnabled = !state.isSubmitting
                    binding.btnPreviewGuest.isEnabled = !state.isSubmitting

                    binding.tilFullName.error = errorText(state.validation.nameError)
                    binding.tilEmail.error = errorText(state.validation.emailError)
                    binding.tilPassword.error = errorText(state.validation.passwordError)
                    binding.tilConfirmPassword.error = errorText(state.validation.confirmPasswordError)

                    if (state.notConfiguredWarning) {
                        Snackbar.make(binding.root, R.string.auth_not_configured_error, Snackbar.LENGTH_LONG)
                            .show()
                        viewModel.consumeMessages()
                    } else if (state.authError != null) {
                        Snackbar.make(binding.root, state.authError, Snackbar.LENGTH_LONG).show()
                        viewModel.consumeMessages()
                    }

                    state.authenticatedUser?.let { user ->
                        val fallbackName = user.email.substringBefore("@")
                            .ifBlank { getString(R.string.dashboard_guest_name) }
                        prefs.signInPreview(
                            name = user.displayName.ifBlank { fallbackName },
                            email = user.email
                        )
                        viewModel.consumeNavigation()
                        openDashboard()
                    }
                }
            }
        }
    }

    private fun showForgotPasswordDialog() {
        val dialogBinding = DialogForgotPasswordBinding.inflate(layoutInflater)
        dialogBinding.etResetEmail.setText(binding.etEmail.text?.toString().orEmpty())

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.auth_forgot_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.auth_cancel, null)
            .setPositiveButton(R.string.auth_forgot_submit, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val email = dialogBinding.etResetEmail.text?.toString().orEmpty()
                val err = AuthValidator.validateEmail(email)
                if (err != null) {
                    dialogBinding.tilResetEmail.error = errorText(err)
                    return@setOnClickListener
                }

                if (!viewModel.uiState.value.isFirebaseConfigured) {
                    dialog.dismiss()
                    Snackbar.make(binding.root, R.string.auth_forgot_not_configured, Snackbar.LENGTH_LONG)
                        .show()
                    return@setOnClickListener
                }

                lifecycleScope.launch {
                    val resetResult = viewModel.sendPasswordReset(email)
                    dialog.dismiss()
                    val msg = if (resetResult.isSuccess) {
                        getString(R.string.auth_forgot_sent)
                    } else {
                        resetResult.exceptionOrNull()?.localizedMessage
                            ?: getString(R.string.state_error_body_default)
                    }
                    Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
                }
            }
        }
        dialog.show()
    }

    private fun errorText(error: AuthValidator.ValidationError?): String? = when (error) {
        AuthValidator.ValidationError.NAME_REQUIRED -> getString(R.string.error_name_required)
        AuthValidator.ValidationError.EMAIL_REQUIRED -> getString(R.string.error_email_required)
        AuthValidator.ValidationError.EMAIL_INVALID -> getString(R.string.error_email_invalid)
        AuthValidator.ValidationError.PASSWORD_REQUIRED -> getString(R.string.error_password_required)
        AuthValidator.ValidationError.PASSWORD_TOO_SHORT -> getString(R.string.error_password_short)
        AuthValidator.ValidationError.PASSWORDS_DO_NOT_MATCH ->
            getString(R.string.error_confirm_password_mismatch)
        null -> null
    }

    private fun openDashboard() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
