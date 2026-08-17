package org.sergiomc.chess.presentation.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import org.sergiomc.chess.presentation.ui.components.dialogs.HelpContent
import org.sergiomc.chess.presentation.ui.components.dialogs.HelpDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.HelpIconButton
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.R
import org.sergiomc.chess.UiText

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    currentLanguage: AppLanguage,
    isLoading: Boolean = false,
    onLanguageChange: (AppLanguage) -> Unit,
    onLoginClick: (String, String) -> Unit,
    onRegisterClick: (String, String, String, String, AppLanguage) -> Unit,
    onGoogleSignInClick: () -> Unit = {},
    onSendPasswordReset: (String) -> Unit,
    savedAccounts: Set<String> = emptySet(),
    prefillEmail: String? = null,
    error: String? = null,
    onClearError: () -> Unit
) {
    var email by remember { mutableStateOf(prefillEmail ?: "") }
    
    // Auto-prefill if the ViewModel signals a pending email switch
    LaunchedEffect(prefillEmail) {
        if (prefillEmail != null) {
            email = prefillEmail
        }
    }

    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showRegisterDialog by remember { mutableStateOf(false) }
    var showAccountSelector by remember { mutableStateOf(false) }

    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regName by remember { mutableStateOf("") }
    var regLastName by remember { mutableStateOf("") }
    var regLanguage by remember { mutableStateOf(currentLanguage) }

    var showHelpDialog by remember { mutableStateOf(false) }

    if (showHelpDialog) {
        HelpDialog(
            title = HelpContent.loginTitle(currentLanguage),
            sections = HelpContent.loginSections(currentLanguage),
            onDismiss = { showHelpDialog = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Help icon row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            HelpIconButton(onClick = { showHelpDialog = true }, uiLanguage = currentLanguage)
        }
        Text(
            text = "VoteChess",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = UiText.appSubtitle(currentLanguage),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text(UiText.email(currentLanguage)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            trailingIcon = {
                if (savedAccounts.isNotEmpty()) {
                    IconButton(onClick = { showAccountSelector = true }) {
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Select account")
                    }
                }
            }
        )

        if (showAccountSelector) {
            AlertDialog(
                onDismissRequest = { showAccountSelector = false },
                title = { Text(if (currentLanguage == AppLanguage.Spanish) "Cuentas guardadas" else "Saved accounts") },
                text = {
                    LazyColumn {
                        items(savedAccounts.toList()) { account ->
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    email = account
                                    showAccountSelector = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(account)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAccountSelector = false }) { Text("Close") }
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(UiText.password(currentLanguage)) },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                val description = if (passwordVisible) "Hide password" else "Show password"

                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(imageVector = image, contentDescription = description)
                }
            },
            singleLine = true
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { onLoginClick(email, password) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        ) {
            if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
            else Text(UiText.login(currentLanguage))
        }

        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
            // Auto-clear error after a delay if you want, but for now just showing it
        }
        
        // Show error if exists
        // Assuming your MainUiState has an 'error' field that you pass or make available to this screen
        // If not, add error as a parameter to LoginScreen


        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = { showRegisterDialog = true },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        ) {
            Text(UiText.createUser(currentLanguage))
        }

        Spacer(modifier = Modifier.height(8.dp))

        var showPasswordResetDialog by remember { mutableStateOf(false) }
        TextButton(onClick = { showPasswordResetDialog = true }) {
            Text(if (currentLanguage == AppLanguage.Spanish) "¿Has olvidado tu contraseña?" else "Forgot password?")
        }

        if (showPasswordResetDialog) {
            var resetEmail by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showPasswordResetDialog = false },
                title = { Text(if (currentLanguage == AppLanguage.Spanish) "Recuperar contraseña" else "Recover password") },
                text = {
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text(UiText.email(currentLanguage)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        onSendPasswordReset(resetEmail)
                        showPasswordResetDialog = false
                    }) {
                        Text(UiText.confirm(currentLanguage))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPasswordResetDialog = false }) {
                        Text(UiText.cancel(currentLanguage))
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Divider ──────────────────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f))
            Text(
                text = if (currentLanguage == AppLanguage.Spanish) "  o  " else "  or  ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Botón Google ─────────────────────────────────────────────────────
        OutlinedButton(
            onClick = onGoogleSignInClick,
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_google),
                contentDescription = "Google",
                tint = Color.Unspecified,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (currentLanguage == AppLanguage.Spanish)
                    "Continuar con Google"
                else
                    "Continue with Google"
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable {
                val next = if (currentLanguage == AppLanguage.Spanish) AppLanguage.English else AppLanguage.Spanish
                onLanguageChange(next)
            }
        ) {
            Icon(
                Icons.Default.Language,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = UiText.languageName(currentLanguage, currentLanguage),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "version: v.${org.sergiomc.chess.BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }

    if (showRegisterDialog) {
        CreateUserDialog(
            email = regEmail,
            onEmailChange = { regEmail = it },
            password = regPassword,
            onPasswordChange = { regPassword = it },
            name = regName,
            onNameChange = { regName = it },
            lastName = regLastName,
            onLastNameChange = { regLastName = it },
            language = regLanguage,
            onLanguageChange = { regLanguage = it },
            languages = listOf(AppLanguage.Spanish, AppLanguage.English),
            uiLanguage = currentLanguage,
            onConfirm = {
                onRegisterClick(regEmail, regPassword, regName, regLastName, regLanguage)
                showRegisterDialog = false
            },
            onDismiss = { showRegisterDialog = false },
            isLoading = isLoading
        )
    }
}

@Composable
fun CreateUserDialog(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    lastName: String,
    onLastNameChange: (String) -> Unit,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    languages: List<AppLanguage>,
    uiLanguage: AppLanguage,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isLoading: Boolean = false
) {
    var passwordVisible by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = UiText.register(uiLanguage),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = { Text(UiText.email(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text(UiText.password(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                        val description = if (passwordVisible) "Hide password" else "Show password"

                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(imageVector = image, contentDescription = description)
                        }
                    },
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text(UiText.name(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = lastName,
                    onValueChange = onLastNameChange,
                    label = { Text(UiText.lastName(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = UiText.selectLanguage(uiLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.Start)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    languages.forEach { lang ->
                        val selected = lang == language
                        OutlinedButton(
                            onClick = { onLanguageChange(lang) },
                            border = if (selected) BorderStroke(
                                2.dp,
                                MaterialTheme.colorScheme.primary
                            ) else null,
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                        ) {
                            Text(UiText.languageName(lang, uiLanguage))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Spacer(modifier = Modifier.height(24.dp))
                Spacer(modifier = Modifier.height(24.dp))
                Spacer(modifier = Modifier.height(24.dp))
                Spacer(modifier = Modifier.height(24.dp))
                Spacer(modifier = Modifier.height(24.dp))
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(UiText.cancel(uiLanguage))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onConfirm, enabled = !isLoading) {
                        if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                        else Text(UiText.confirm(uiLanguage))
                    }
                }
            }
        }
    }
}
