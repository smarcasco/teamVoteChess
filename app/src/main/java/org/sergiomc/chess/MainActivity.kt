package org.sergiomc.chess

import android.util.Patterns
import android.os.Bundle
import android.content.Intent
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.sergiomc.chess.ui.theme.TeamVoteChessTheme

private enum class AppScreen {
    Login,
    Home
}

private enum class AuthFlow {
    Login,
    Register,
    Anonymous
}

private fun mapAuthErrorMessage(exception: Exception?, flow: AuthFlow): String {
    val errorCode = (exception as? FirebaseAuthException)?.errorCode

    return when (errorCode) {
        "ERROR_INVALID_EMAIL" -> "El correo no tiene un formato valido."
        "ERROR_USER_NOT_FOUND" -> "No existe ninguna cuenta con ese correo."
        "ERROR_WRONG_PASSWORD" -> "La contrasena es incorrecta."
        "ERROR_INVALID_LOGIN_CREDENTIALS" -> "El correo o la contrasena no son correctos."
        "ERROR_INVALID_CREDENTIAL" -> "El correo o la contrasena no son correctos."
        "ERROR_USER_DISABLED" -> "Esta cuenta esta desactivada."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "Ya existe una cuenta registrada con ese correo."
        "ERROR_WEAK_PASSWORD" -> "La contrasena es demasiado debil. Usa al menos 6 caracteres."
        "ERROR_TOO_MANY_REQUESTS" -> "Has hecho demasiados intentos. Espera un momento e intentalo otra vez."
        "ERROR_NETWORK_REQUEST_FAILED" -> "No hay conexion a internet. Revisa tu red e intentalo de nuevo."
        "ERROR_OPERATION_NOT_ALLOWED" -> when (flow) {
            AuthFlow.Login, AuthFlow.Register ->
                "El acceso con correo y contrasena no esta habilitado en Firebase. Activalo en Authentication > Sign-in method."
            AuthFlow.Anonymous ->
                "El acceso anonimo no esta habilitado en Firebase. Activalo en Authentication > Sign-in method."
        }
        else -> when (flow) {
            AuthFlow.Login -> "No se pudo iniciar sesion. Intentalo de nuevo."
            AuthFlow.Register -> "No se pudo crear la cuenta. Intentalo de nuevo."
            AuthFlow.Anonymous -> "No se pudo acceder como anonimo. Intentalo de nuevo."
        }
    }
}

private fun isWrongPasswordError(exception: Exception?): Boolean {
    val code = (exception as? FirebaseAuthException)?.errorCode
    return code == "ERROR_WRONG_PASSWORD" ||
        code == "ERROR_INVALID_LOGIN_CREDENTIALS" ||
        code == "ERROR_INVALID_CREDENTIAL"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TeamVoteChessTheme {
                val auth = remember { FirebaseAuth.getInstance() }
                var currentScreen by remember {
                    mutableStateOf(
                        if (auth.currentUser != null) AppScreen.Home else AppScreen.Login
                    )
                }
                var loggedUsername by remember {
                    mutableStateOf(auth.currentUser?.email.orEmpty())
                }
                var authErrorMessage by remember { mutableStateOf<String?>(null) }
                var showRecoverPasswordDialog by remember { mutableStateOf(false) }
                var recoverPasswordEmail by remember { mutableStateOf("") }
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(authErrorMessage) {
                    val message = authErrorMessage
                    if (!message.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(message)
                        authErrorMessage = null
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { innerPadding ->
                    when (currentScreen) {
                        AppScreen.Login -> LoginScreen(
                            modifier = Modifier.padding(innerPadding),
                            onLoginClick = { email, password ->
                                val normalizedEmail = email.trim()
                                if (normalizedEmail.isBlank() || password.isBlank()) {
                                    authErrorMessage = "Introduce correo y contrasena para iniciar sesion."
                                } else {
                                    auth.signInWithEmailAndPassword(normalizedEmail, password)
                                        .addOnCompleteListener(this@MainActivity) { task ->
                                            if (task.isSuccessful) {
                                                authErrorMessage = null
                                                loggedUsername = auth.currentUser?.email ?: normalizedEmail
                                                currentScreen = AppScreen.Home
                                            } else {
                                                val loginException = task.exception
                                                authErrorMessage = mapAuthErrorMessage(
                                                    loginException,
                                                    AuthFlow.Login
                                                )

                                                if (
                                                    isWrongPasswordError(loginException) &&
                                                    Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches()
                                                ) {
                                                    recoverPasswordEmail = normalizedEmail
                                                    showRecoverPasswordDialog = true
                                                }
                                            }
                                        }
                                }
                            },
                            onAnonymousClick = {
                                auth.signInAnonymously()
                                    .addOnCompleteListener(this@MainActivity) { task ->
                                        if (task.isSuccessful) {
                                            authErrorMessage = null
                                            loggedUsername = "Anónimo"
                                            currentScreen = AppScreen.Home
                                        } else {
                                            authErrorMessage = mapAuthErrorMessage(
                                                task.exception,
                                                AuthFlow.Anonymous
                                            )
                                        }
                                    }
                            },
                            onCreateUserClick = { email, registerPassword, name, lastName, _ ->
                                val normalizedEmail = email.trim()
                                auth.createUserWithEmailAndPassword(normalizedEmail, registerPassword)
                                    .addOnCompleteListener(this@MainActivity) { task ->
                                        if (task.isSuccessful) {
                                            authErrorMessage = null
                                            val fullName = listOf(name.trim(), lastName.trim())
                                                .filter { it.isNotBlank() }
                                                .joinToString(" ")
                                            loggedUsername = fullName.ifBlank {
                                                auth.currentUser?.email ?: normalizedEmail
                                            }
                                            currentScreen = AppScreen.Home
                                        } else {
                                            authErrorMessage = mapAuthErrorMessage(
                                                task.exception,
                                                AuthFlow.Register
                                            )
                                        }
                                    }
                            },
                            onClearError = { authErrorMessage = null }
                        )

                        AppScreen.Home -> HomeScreen(
                            modifier = Modifier.padding(innerPadding),
                            username = loggedUsername,
                            onCreateGameClick = {
                                val intent = Intent(this@MainActivity, ChessActivity::class.java)
                                startActivity(intent)
                            },
                            onLogoutClick = {
                                auth.signOut()
                                loggedUsername = ""
                                currentScreen = AppScreen.Login
                            }
                        )
                    }

                    if (showRecoverPasswordDialog) {
                        AlertDialog(
                            onDismissRequest = { showRecoverPasswordDialog = false },
                            title = { Text("Recuperar contraseña") },
                            text = { Text("¿Quieres recuperar la contraseña?") },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        showRecoverPasswordDialog = false
                                        auth.sendPasswordResetEmail(recoverPasswordEmail)
                                            .addOnCompleteListener(this@MainActivity) { resetTask ->
                                                authErrorMessage = if (resetTask.isSuccessful) {
                                                    "Te hemos enviado un correo para recuperar la contraseña."
                                                } else {
                                                    mapAuthErrorMessage(
                                                        resetTask.exception,
                                                        AuthFlow.Login
                                                    )
                                                }
                                            }
                                    }
                                ) {
                                    Text("Sí, recuperar")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showRecoverPasswordDialog = false }) {
                                    Text("Cancelar")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    onLoginClick: (String, String) -> Unit = { _, _ -> },
    onAnonymousClick: () -> Unit = {},
    onCreateUserClick: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onClearError: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var registerEmail by remember { mutableStateOf("") }
    var registerPassword by remember { mutableStateOf("") }
    var registerName by remember { mutableStateOf("") }
    var registerLastName by remember { mutableStateOf("") }
    val languages = listOf("Español", "Inglés")
    var selectedLanguage by remember { mutableStateOf(languages.first()) }
    var languageExpanded by remember { mutableStateOf(false) }
    var showValidationErrors by remember { mutableStateOf(false) }
    val isEmailValid = Patterns.EMAIL_ADDRESS.matcher(registerEmail.trim()).matches()
    val isRegisterPasswordValid = registerPassword.length >= 6
    val canCreateUser = isEmailValid && isRegisterPasswordValid

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                onClearError()
            },
            label = { Text("Correo electrónico") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                onClearError()
            },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )

        Button(
            onClick = {
                onLoginClick(email, password)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp)
        ) {
            Text("Logarse")
        }

        Button(
            onClick = {
                onAnonymousClick()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            Text("Acceso Anónimo")
        }

        Button(
            onClick = {
                showCreateUserDialog = true
                showValidationErrors = false
                onClearError()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            Text("Crear usuario")
        }


        if (showCreateUserDialog) {
            CreateUserDialog(
                email = registerEmail,
                onEmailChange = { registerEmail = it },
                password = registerPassword,
                onPasswordChange = { registerPassword = it },
                name = registerName,
                onNameChange = { registerName = it },
                lastName = registerLastName,
                onLastNameChange = { registerLastName = it },
                selectedLanguage = selectedLanguage,
                onSelectedLanguageChange = { selectedLanguage = it },
                isLanguageExpanded = languageExpanded,
                onLanguageExpandedChange = { languageExpanded = it },
                languages = languages,
                onDismiss = { showCreateUserDialog = false },
                onClear = {
                    registerEmail = ""
                    registerPassword = ""
                    registerName = ""
                    registerLastName = ""
                    selectedLanguage = languages.first()
                    languageExpanded = false
                    showValidationErrors = false
                },
                onConfirm = {
                    if (canCreateUser) {
                        onCreateUserClick(
                            registerEmail,
                            registerPassword,
                            registerName,
                            registerLastName,
                            selectedLanguage
                        )
                        showCreateUserDialog = false
                    } else {
                        showValidationErrors = true
                    }
                },
                isEmailValid = isEmailValid,
                isPasswordValid = isRegisterPasswordValid,
                showValidationErrors = showValidationErrors,
                canCreateUser = canCreateUser
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateUserDialog(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    lastName: String,
    onLastNameChange: (String) -> Unit,
    selectedLanguage: String,
    onSelectedLanguageChange: (String) -> Unit,
    isLanguageExpanded: Boolean,
    onLanguageExpandedChange: (Boolean) -> Unit,
    languages: List<String>,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onConfirm: () -> Unit,
    isEmailValid: Boolean,
    isPasswordValid: Boolean,
    showValidationErrors: Boolean,
    canCreateUser: Boolean
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        title = { Text("Registro de usuario") },
        text = {
            Column {
                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = { Text("Correo electrónico") },
                    isError = showValidationErrors && !isEmailValid,
                    supportingText = {
                        if (showValidationErrors && !isEmailValid) {
                            Text("Introduce un correo válido")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = showValidationErrors && !isPasswordValid,
                    supportingText = {
                        if (showValidationErrors && !isPasswordValid) {
                            Text("La contraseña debe tener al menos 6 caracteres")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text("Nombre") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )

                OutlinedTextField(
                    value = lastName,
                    onValueChange = onLastNameChange,
                    label = { Text("Apellidos") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )

                ExposedDropdownMenuBox(
                    expanded = isLanguageExpanded,
                    onExpandedChange = { onLanguageExpandedChange(!isLanguageExpanded) },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    OutlinedTextField(
                        value = selectedLanguage,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Idioma") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = isLanguageExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = isLanguageExpanded,
                        onDismissRequest = { onLanguageExpandedChange(false) }
                    ) {
                        languages.forEach { language ->
                            DropdownMenuItem(
                                text = { Text(language) },
                                onClick = {
                                    onSelectedLanguageChange(language)
                                    onLanguageExpandedChange(false)
                                }
                            )
                        }
                    }
                }

                TextButton(
                    onClick = onClear,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 8.dp)
                ) {
                    Text("Limpiar")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = canCreateUser) {
                Text("Crear usuario")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun HomeScreen(
    username: String,
    modifier: Modifier = Modifier,
    onCreateGameClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {}
) {
    var showLogoutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text(
            text = "Usuario logado: $username",
            style = MaterialTheme.typography.labelSmall
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = {
                    onCreateGameClick()
                },
                modifier = Modifier.fillMaxWidth(0.85f)
            ) {
                Text("Crear Partida")
            }

            Button(
                onClick = {
                    // Placeholder para futura lógica de buscar partida.
                },
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .padding(top = 12.dp)
            ) {
                Text("Buscar Partida")
            }

            Button(
                onClick = {
                    showLogoutDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .padding(top = 20.dp)
            ) {
                Text("Cerrar sesión")
            }
        }

        if (showLogoutDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutDialog = false },
                title = { Text("Cerrar sesión") },
                text = { Text("¿Quieres cerrar sesión?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showLogoutDialog = false
                            onLogoutClick()
                        }
                    ) {
                        Text("Cerrar sesión")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutDialog = false }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    TeamVoteChessTheme {
        LoginScreen()
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    TeamVoteChessTheme {
        HomeScreen(username = "Sergio")
    }
}
