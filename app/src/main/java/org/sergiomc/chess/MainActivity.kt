package org.sergiomc.chess

import android.util.Patterns
import android.os.Bundle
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.ui.theme.TeamVoteChessTheme

private enum class AppScreen {
    Login,
    Home
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TeamVoteChessTheme {
                var currentScreen by remember { mutableStateOf(AppScreen.Login) }
                var loggedUsername by remember { mutableStateOf("") }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    when (currentScreen) {
                        AppScreen.Login -> LoginScreen(
                            modifier = Modifier.padding(innerPadding),
                            onLoginClick = { username ->
                                loggedUsername = username.ifBlank { "Usuario" }
                                currentScreen = AppScreen.Home
                            },
                            onAnonymousClick = {
                                loggedUsername = "Anónimo"
                                currentScreen = AppScreen.Home
                            }
                        )

                        AppScreen.Home -> HomeScreen(
                            modifier = Modifier.padding(innerPadding),
                            username = loggedUsername,
                            onLogoutClick = {
                                loggedUsername = ""
                                currentScreen = AppScreen.Login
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
    onLoginClick: (String) -> Unit = {},
    onAnonymousClick: () -> Unit = {},
    onCreateUserClick: (String, String, String, String) -> Unit = { _, _, _, _ -> }
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var registerEmail by remember { mutableStateOf("") }
    var registerName by remember { mutableStateOf("") }
    var registerLastName by remember { mutableStateOf("") }
    val languages = listOf("Español", "Inglés")
    var selectedLanguage by remember { mutableStateOf(languages.first()) }
    var languageExpanded by remember { mutableStateOf(false) }
    var showEmailError by remember { mutableStateOf(false) }
    val isEmailValid = Patterns.EMAIL_ADDRESS.matcher(registerEmail.trim()).matches()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Usuario") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )

        Button(
            onClick = {
                onLoginClick(username)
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
                showEmailError = false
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
                onConfirm = {
                    if (isEmailValid) {
                        onCreateUserClick(registerEmail, registerName, registerLastName, selectedLanguage)
                        showCreateUserDialog = false
                    } else {
                        showEmailError = true
                    }
                }
                ,
                isEmailValid = isEmailValid,
                showEmailError = showEmailError
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateUserDialog(
    email: String,
    onEmailChange: (String) -> Unit,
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
    onConfirm: () -> Unit,
    isEmailValid: Boolean,
    showEmailError: Boolean
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registro de usuario") },
        text = {
            Column {
                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = { Text("Correo electrónico") },
                    isError = showEmailError && !isEmailValid,
                    supportingText = {
                        if (showEmailError && !isEmailValid) {
                            Text("Introduce un correo válido")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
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
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = isEmailValid) {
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
                    // Placeholder para futura lógica de crear partida.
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
