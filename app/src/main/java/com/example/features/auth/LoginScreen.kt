package com.example.features.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.UberWordmark
import com.example.model.UserRole
import com.example.theme.UberColors
import com.example.viewmodel.UberViewModel

@Composable
fun LoginScreen(viewModel: UberViewModel) {
  var nameInput by remember { mutableStateOf("") }
  var emailInput by remember { mutableStateOf("") }
  var phoneInput by remember { mutableStateOf("") }
  var passwordInput by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(UberColors.White)
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.Center,
  ) {
    UberWordmark(fontSize = 42.sp)
    Spacer(Modifier.height(6.dp))
    Text(
      text = "Ubertinho Matinhos · Kwid BDB3C56",
      style = MaterialTheme.typography.bodyLarge,
      color = UberColors.SecondaryText,
    )
    Spacer(Modifier.height(24.dp))

    Text("Cadastro", style = MaterialTheme.typography.titleLarge, color = UberColors.Black)
    Spacer(Modifier.height(12.dp))

    OutlinedTextField(
      value = nameInput,
      onValueChange = {
        nameInput = it
        errorMessage = null
      },
      label = { Text("Nome") },
      placeholder = { Text("Seu nome completo") },
      singleLine = true,
      keyboardOptions =
        KeyboardOptions(
          capitalization = KeyboardCapitalization.Words,
          imeAction = ImeAction.Next,
        ),
      modifier = Modifier.fillMaxWidth().testTag("register_name_input"),
    )
    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
      value = emailInput,
      onValueChange = {
        emailInput = it
        errorMessage = null
      },
      label = { Text("E-mail") },
      placeholder = { Text("seuemail@exemplo.com") },
      singleLine = true,
      keyboardOptions =
        KeyboardOptions(
          keyboardType = KeyboardType.Email,
          imeAction = ImeAction.Next,
        ),
      modifier = Modifier.fillMaxWidth().testTag("register_email_input"),
    )
    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
      value = phoneInput,
      onValueChange = {
        phoneInput = it
        errorMessage = null
      },
      label = { Text("Celular") },
      placeholder = { Text("(41) 99999-9999") },
      singleLine = true,
      keyboardOptions =
        KeyboardOptions(
          keyboardType = KeyboardType.Phone,
          imeAction = ImeAction.Next,
        ),
      modifier = Modifier.fillMaxWidth().testTag("register_phone_input"),
    )
    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
      value = passwordInput,
      onValueChange = {
        passwordInput = it
        errorMessage = null
      },
      label = { Text("Senha") },
      placeholder = { Text("Crie uma senha") },
      singleLine = true,
      visualTransformation =
        if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
      trailingIcon = {
        IconButton(onClick = { passwordVisible = !passwordVisible }) {
          Icon(
            imageVector =
              if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
            contentDescription = if (passwordVisible) "Ocultar senha" else "Mostrar senha",
            tint = UberColors.SecondaryText,
          )
        }
      },
      keyboardOptions =
        KeyboardOptions(
          keyboardType = KeyboardType.Password,
          imeAction = ImeAction.Done,
        ),
      modifier = Modifier.fillMaxWidth().testTag("register_password_input"),
    )

    if (errorMessage != null) {
      Spacer(Modifier.height(8.dp))
      Text(
        text = errorMessage!!,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }

    Spacer(Modifier.height(18.dp))

    Button(
      onClick = {
        val name = nameInput.trim()
        val email = emailInput.trim()
        val phone = phoneInput.trim()
        val password = passwordInput
        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty()) {
          errorMessage = "Preencha nome, e-mail, celular e senha para continuar."
        } else {
          viewModel.updateRiderProfile(name, email, phone, password)
          viewModel.setUserRole(UserRole.Client)
        }
      },
      colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("login_client_mode"),
    ) {
      Text("Cadastrar e Entrar", style = MaterialTheme.typography.titleMedium)
    }

    Spacer(Modifier.height(14.dp))

    Surface(
      color = UberColors.SelectedRow,
      shape = RoundedCornerShape(12.dp),
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .clickable { viewModel.setUserRole(UserRole.DriverAdmin) }
          .testTag("login_driver_mode"),
    ) {
      Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Painel da Motorista (Sabrina)", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
          Text("Gerenciar Kwid BDB3C56 e corridas", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
        }
      }
    }
  }
}
