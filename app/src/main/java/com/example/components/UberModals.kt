package com.example.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.features.auth.ManageDriverFriendsSheet
import com.example.features.commerce.BecomeCommerceCheckoutSheet
import com.example.features.commerce.BecomeCommerceSetupSheet
import com.example.features.commerce.CommerceStoreDetailSheet
import com.example.model.ActiveSheetModal
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UberModalHost(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val modal = uiState.activeModal
  if (modal == ActiveSheetModal.None) return

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = { viewModel.closeModal() },
    sheetState = sheetState,
    containerColor = UberColors.White,
    contentColor = UberColors.Black,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
    ) {
      when (modal) {
        ActiveSheetModal.PickupTime -> PickupTimeSheet(uiState, viewModel)
        ActiveSheetModal.RiderTarget -> RiderTargetSheet(uiState, viewModel)
        ActiveSheetModal.SeatOption -> SeatOptionSheet(uiState, viewModel)
        ActiveSheetModal.PaymentMethod -> PaymentMethodSheet(uiState, viewModel)
        ActiveSheetModal.DriverChat -> DriverChatSheet(uiState, viewModel)
        ActiveSheetModal.DriverCall -> DriverCallSheet(uiState, viewModel)
        ActiveSheetModal.ShareTrip -> ShareTripSheet(uiState, viewModel)
        ActiveSheetModal.CustomTip -> CustomTipSheet(viewModel)
        ActiveSheetModal.UberOnePromo -> UberOneSheet(uiState, viewModel)
        is ActiveSheetModal.ServiceDetail -> ServiceDetailSheet(modal, viewModel)
        is ActiveSheetModal.AccountRowDetail -> AccountDetailSheet(modal, viewModel)
        is ActiveSheetModal.SavedPlaceDetail -> SavedPlaceSheet(modal, viewModel)
        ActiveSheetModal.AddDriver -> if (uiState.isSuperAdmin) AddDriverSheet(viewModel)
        ActiveSheetModal.AddRide -> AddRideSheet(viewModel)
        ActiveSheetModal.ManageFriends -> ManageDriverFriendsSheet(uiState, viewModel)
        ActiveSheetModal.BecomeDriverCheckout -> BecomeDriverCheckoutSheet(uiState, viewModel)
        ActiveSheetModal.BecomeCommerceCheckout -> BecomeCommerceCheckoutSheet(uiState, viewModel)
        is ActiveSheetModal.CommerceStoreDetail -> CommerceStoreDetailSheet(modal.commerce, uiState, viewModel)
        ActiveSheetModal.BecomeCommerceSetup -> BecomeCommerceSetupSheet(uiState, viewModel)
        ActiveSheetModal.EditClientPhone -> EditClientPhoneSheet(uiState, viewModel)
        ActiveSheetModal.None -> Unit
      }
    }
  }
}

@Composable
private fun PickupTimeSheet(uiState: UberUiState, viewModel: UberViewModel) {
  val options = listOf("Agora", "Em 15 min", "Hoje, 17:30", "Amanhã, 08:30")
  Text("Quando deseja embarcar?", style = MaterialTheme.typography.titleLarge)
  Spacer(Modifier.height(14.dp))
  options.forEach { option ->
    val selected = uiState.pickupTimeLabel == option
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(if (selected) UberColors.SelectedRow else UberColors.White)
          .clickable { viewModel.setPickupTime(option) }
          .padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(Icons.Filled.Schedule, contentDescription = null, tint = UberColors.Black)
      Spacer(Modifier.width(12.dp))
      Text(option, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
      if (selected) Icon(Icons.Filled.Check, contentDescription = "Selecionado", tint = UberColors.Black)
    }
  }
}

@Composable
private fun RiderTargetSheet(uiState: UberUiState, viewModel: UberViewModel) {
  val options = listOf("Para mim", "Passageiro convidado", "Família")
  Text("Quem vai viajar?", style = MaterialTheme.typography.titleLarge)
  Spacer(Modifier.height(14.dp))
  options.forEach { option ->
    val selected = uiState.riderTargetLabel == option
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(if (selected) UberColors.SelectedRow else UberColors.White)
          .clickable { viewModel.setRiderTarget(option) }
          .padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(option, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
      if (selected) Icon(Icons.Filled.Check, contentDescription = "Selecionado", tint = UberColors.Black)
    }
  }
}

@Composable
private fun SeatOptionSheet(uiState: UberUiState, viewModel: UberViewModel) {
  var seats by remember(uiState.selectedSeats) { mutableStateOf(uiState.selectedSeats) }
  var pref by remember(uiState.seatPreference) { mutableStateOf(uiState.seatPreference) }
  val prefs = listOf("Indiferente", "Banco da frente", "Banco traseiro", "Com porta-malas")

  Text("Opções de lugar", style = MaterialTheme.typography.titleLarge)
  Spacer(Modifier.height(4.dp))
  Text(
    "Informe quantos lugares precisa e se tem preferência no carro.",
    style = MaterialTheme.typography.bodySmall,
    color = UberColors.SecondaryText,
  )
  Spacer(Modifier.height(14.dp))
  Text("Quantidade de lugares", style = MaterialTheme.typography.labelLarge, color = UberColors.Black)
  Spacer(Modifier.height(8.dp))
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    (1..4).forEach { count ->
      val selected = seats == count
      Surface(
        color = if (selected) UberColors.Black else UberColors.SelectedRow,
        shape = RoundedCornerShape(12.dp),
        modifier =
          Modifier
            .weight(1f)
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { seats = count }
            .testTag("seat_count_$count"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "$count ${if (count == 1) "lugar" else "lugares"}",
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) UberColors.White else UberColors.Black,
          )
        }
      }
    }
  }

  Spacer(Modifier.height(16.dp))
  Text("Preferência no veículo", style = MaterialTheme.typography.labelLarge, color = UberColors.Black)
  Spacer(Modifier.height(8.dp))
  prefs.forEach { option ->
    val selected = pref == option
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(if (selected) UberColors.SelectedRow else UberColors.White)
          .clickable { pref = option }
          .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(option, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
      if (selected) Icon(Icons.Filled.Check, contentDescription = "Selecionado", tint = UberColors.Black)
    }
  }

  Spacer(Modifier.height(14.dp))
  Button(
    onClick = { viewModel.setSeatOption(seats, pref) },
    colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_seat_option_button"),
  ) {
    Text("Confirmar lugar", style = MaterialTheme.typography.titleMedium)
  }
}

@Composable
private fun PaymentMethodSheet(uiState: UberUiState, viewModel: UberViewModel) {
  val options = listOf(Brand.DEFAULT_PAYMENT, "Pix Direto ao Motorista", "Dinheiro", "Cartão na Maquininha")
  Text("Forma de pagamento", style = MaterialTheme.typography.titleLarge)
  Spacer(Modifier.height(14.dp))
  options.forEach { option ->
    val selected = uiState.paymentMethodLabel == option
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(if (selected) UberColors.SelectedRow else UberColors.White)
          .clickable { viewModel.setPaymentMethod(option) }
          .padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(Icons.Filled.CreditCard, contentDescription = null, tint = UberColors.Black)
      Spacer(Modifier.width(12.dp))
      Text(option, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
      if (selected) Icon(Icons.Filled.Check, contentDescription = "Selecionado", tint = UberColors.Black)
    }
  }
  Spacer(Modifier.height(14.dp))
  PaymentIntermediaryNotice(compact = false)
}

@Composable
private fun EditClientPhoneSheet(uiState: UberUiState, viewModel: UberViewModel) {
  var nameInput by remember(uiState.rider.name) { mutableStateOf(uiState.rider.name) }
  var phoneInput by remember(uiState.rider.phone) { mutableStateOf(uiState.rider.phone) }

  Text("Telefone / WhatsApp Obrigatório", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
  Spacer(Modifier.height(4.dp))
  Text(
    text = "O cadastro do seu telefone/WhatsApp com DDD é obrigatório para usar corridas e fazer pedidos no Mytinhos.",
    style = MaterialTheme.typography.bodySmall,
    color = UberColors.SecondaryText,
  )
  Spacer(Modifier.height(12.dp))
  OutlinedTextField(
    value = nameInput,
    onValueChange = { nameInput = it },
    label = { Text("Seu Nome") },
    singleLine = true,
    modifier = Modifier.fillMaxWidth().testTag("edit_client_name_input"),
  )
  Spacer(Modifier.height(8.dp))
  OutlinedTextField(
    value = phoneInput,
    onValueChange = { phoneInput = it.filter { ch -> ch.isDigit() || ch == ' ' || ch == '-' || ch == '(' || ch == ')' || ch == '+' } },
    label = { Text("Telefone / WhatsApp com DDD *") },
    placeholder = { Text("Ex: 41999990000") },
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
    singleLine = true,
    modifier = Modifier.fillMaxWidth().testTag("edit_client_phone_input"),
  )
  if (uiState.clientPhoneNotice != null) {
    Spacer(Modifier.height(8.dp))
    Text(uiState.clientPhoneNotice, style = MaterialTheme.typography.bodySmall, color = UberColors.ErrorRed)
  }
  Spacer(Modifier.height(14.dp))
  Button(
    onClick = { viewModel.saveClientPhoneRegistration(nameInput, phoneInput) },
    colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_client_phone_button"),
  ) {
    Text("Salvar Telefone / WhatsApp", style = MaterialTheme.typography.titleMedium)
  }
}

@Composable
private fun DriverChatSheet(uiState: UberUiState, viewModel: UberViewModel) {
  var draft by remember { mutableStateOf("") }
  val driver = uiState.selectedProduct.driver
  Text("Message ${driver.name}", style = MaterialTheme.typography.titleLarge)
  Text(
    "${driver.vehicleColor} ${driver.vehicleModel} · ${driver.plate}",
    style = MaterialTheme.typography.bodyMedium,
    color = UberColors.SecondaryText,
  )
  Spacer(Modifier.height(14.dp))
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    uiState.chatMessages.forEach { msg ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.fromRider) Arrangement.End else Arrangement.Start,
      ) {
        Surface(
          color = if (msg.fromRider) UberColors.Black else UberColors.SelectedRow,
          shape = RoundedCornerShape(14.dp),
        ) {
          Text(
            text = msg.text,
            color = if (msg.fromRider) UberColors.White else UberColors.Black,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          )
        }
      }
    }
  }
  Spacer(Modifier.height(12.dp))
  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    listOf("Estou aguardando na esquina", "Já estou saindo").forEach { quick ->
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.clickable { viewModel.sendChatMessage(quick) },
      ) {
        Text(
          quick,
          style = MaterialTheme.typography.labelMedium,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
    }
  }
  Spacer(Modifier.height(12.dp))
  Row(verticalAlignment = Alignment.CenterVertically) {
    OutlinedTextField(
      value = draft,
      onValueChange = { draft = it },
      placeholder = { Text(Brand.Copy.SEND_A_MESSAGE) },
      singleLine = true,
      modifier = Modifier.weight(1f),
    )
    Spacer(Modifier.width(8.dp))
    IconButton(
      onClick = {
        viewModel.sendChatMessage(draft)
        draft = ""
      },
      modifier =
        Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(UberColors.Black),
    ) {
      Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = UberColors.White)
    }
  }
}

@Composable
private fun DriverCallSheet(uiState: UberUiState, viewModel: UberViewModel) {
  val driver = uiState.selectedProduct.driver
  Row(verticalAlignment = Alignment.CenterVertically) {
    DriverAvatar(usesMarcusPhoto = driver.usesMarcusPhoto, name = driver.name, size = 56.dp)
    Spacer(Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text("Call ${driver.name}", style = MaterialTheme.typography.titleLarge)
      Text("Number masked for privacy", style = MaterialTheme.typography.bodyMedium, color = UberColors.SecondaryText)
    }
  }
  Spacer(Modifier.height(20.dp))
  Button(
    onClick = { viewModel.closeModal() },
    colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().height(52.dp),
  ) {
    Icon(Icons.Filled.Call, contentDescription = null)
    Spacer(Modifier.width(8.dp))
    Text("Place Masked Call", style = MaterialTheme.typography.titleMedium)
  }
}

@Composable
private fun ShareTripSheet(uiState: UberUiState, viewModel: UberViewModel) {
  val clipboard = LocalClipboardManager.current
  Text(Brand.Copy.SHARE_TRIP_STATUS, style = MaterialTheme.typography.titleLarge)
  Text(
    "Compartilhe os detalhes da sua corrida até ${uiState.selectedDestination?.name ?: "Matinhos"}.",
    style = MaterialTheme.typography.bodyMedium,
    color = UberColors.SecondaryText,
  )
  Spacer(Modifier.height(14.dp))
  uiState.contacts.forEach { contact ->
    val selected = uiState.sharedContactIds.contains(contact.id)
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .clickable { viewModel.toggleShareContact(contact.id) }
          .padding(vertical = 10.dp, horizontal = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(contact.colorHex)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          contact.initials,
          color = UberColors.White,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(contact.name, style = MaterialTheme.typography.titleMedium)
        Text(contact.phone, style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
      }
      Box(
        modifier =
          Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) UberColors.Black else UberColors.White)
            .border(1.5.dp, if (selected) UberColors.Black else UberColors.ChipBorder, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        if (selected) Icon(Icons.Filled.Check, contentDescription = "Selected", tint = UberColors.White, modifier = Modifier.size(14.dp))
      }
    }
    HorizontalDivider(color = UberColors.Divider)
  }
  Spacer(Modifier.height(14.dp))
  OutlinedButton(
    onClick = {
      clipboard.setText(AnnotatedString("https://trip.uber.com/live/sf-8mrc215"))
      viewModel.markLinkCopied()
    },
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("copy_share_link_button"),
  ) {
    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(
      if (uiState.shareLinkCopied) Brand.Copy.LINK_COPIED else Brand.Copy.COPY_SHARE_LINK,
      color = UberColors.UberBlue,
      style = MaterialTheme.typography.titleMedium,
    )
  }
  Spacer(Modifier.height(10.dp))
  Button(
    onClick = { viewModel.closeModal() },
    colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_share_trip_button"),
  ) {
    Text(Brand.Copy.SAVE, style = MaterialTheme.typography.titleMedium)
  }
}

@Composable
private fun CustomTipSheet(viewModel: UberViewModel) {
  var text by remember { mutableStateOf("") }
  Text(Brand.Copy.ENTER_CUSTOM_AMOUNT, style = MaterialTheme.typography.titleLarge)
  Spacer(Modifier.height(12.dp))
  OutlinedTextField(
    value = text,
    onValueChange = { input -> text = input.filter { it.isDigit() || it == '.' } },
    prefix = { Text("R$ ") },
    placeholder = { Text("5.00") },
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )
  Spacer(Modifier.height(16.dp))
  Button(
    onClick = {
      val parsed = text.toDoubleOrNull() ?: 0.0
      viewModel.setCustomTip(parsed)
    },
    colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().height(52.dp),
  ) {
    Text("Aplicar gorjeta", style = MaterialTheme.typography.titleMedium)
  }
}

@Composable
private fun UberOneSheet(uiState: UberUiState, viewModel: UberViewModel) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(Icons.Filled.Star, contentDescription = null, tint = UberColors.StarGold, modifier = Modifier.size(28.dp))
    Spacer(Modifier.width(10.dp))
    Text(Brand.Copy.UBER_ONE, style = MaterialTheme.typography.headlineSmall)
  }
  Spacer(Modifier.height(8.dp))
  Text(
    "Save with 6% Uber One credits on eligible rides, top-rated drivers, and $0 delivery fees.",
    style = MaterialTheme.typography.bodyMedium,
    color = UberColors.SecondaryText,
  )
  Spacer(Modifier.height(18.dp))
  Button(
    onClick = { viewModel.toggleUberOne() },
    colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().height(52.dp),
  ) {
    Text(
      if (uiState.rider.uberOneActive) "Uber One Active ✓" else Brand.Copy.UBER_ONE_CTA,
      style = MaterialTheme.typography.titleMedium,
    )
  }
}

@Composable
private fun ServiceDetailSheet(modal: ActiveSheetModal.ServiceDetail, viewModel: UberViewModel) {
  Text(modal.service.title, style = MaterialTheme.typography.headlineSmall)
  Spacer(Modifier.height(6.dp))
  Text(modal.service.subtitle, style = MaterialTheme.typography.bodyLarge, color = UberColors.SecondaryText)
  Spacer(Modifier.height(18.dp))
  Button(
    onClick = {
      viewModel.closeModal()
      viewModel.openWhereTo()
    },
    colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().height(52.dp),
  ) {
    Text("Book ${modal.service.title}", style = MaterialTheme.typography.titleMedium)
  }
}

@Composable
private fun AccountDetailSheet(modal: ActiveSheetModal.AccountRowDetail, viewModel: UberViewModel) {
  Text(modal.title, style = MaterialTheme.typography.headlineSmall)
  Spacer(Modifier.height(8.dp))
  Text(modal.body, style = MaterialTheme.typography.bodyLarge, color = UberColors.SecondaryText)
  Spacer(Modifier.height(18.dp))
  Button(
    onClick = { viewModel.closeModal() },
    colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().height(52.dp),
  ) {
    Text("Done", style = MaterialTheme.typography.titleMedium)
  }
}

@Composable
private fun SavedPlaceSheet(modal: ActiveSheetModal.SavedPlaceDetail, viewModel: UberViewModel) {
  Text("${modal.label} · ${modal.place.name}", style = MaterialTheme.typography.headlineSmall)
  Spacer(Modifier.height(6.dp))
  Text(modal.place.address, style = MaterialTheme.typography.bodyLarge, color = UberColors.SecondaryText)
  Spacer(Modifier.height(18.dp))
  Button(
    onClick = { viewModel.selectDestination(modal.place) },
    colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().height(52.dp),
  ) {
    Text("Ride to ${modal.place.name}", style = MaterialTheme.typography.titleMedium)
  }
}

@Composable
private fun AddDriverSheet(viewModel: UberViewModel) {
  var name by remember { mutableStateOf("") }
  var model by remember { mutableStateOf("") }
  var color by remember { mutableStateOf("") }
  var plate by remember { mutableStateOf("") }

  Text("Cadastrar Novo Motorista", style = MaterialTheme.typography.headlineSmall)
  Spacer(Modifier.height(14.dp))
  OutlinedTextField(
    value = name,
    onValueChange = { name = it },
    placeholder = { Text("Nome do motorista (ex: Carlos)") },
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )
  Spacer(Modifier.height(10.dp))
  OutlinedTextField(
    value = model,
    onValueChange = { model = it },
    placeholder = { Text("Modelo do carro (ex: Corolla)") },
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )
  Spacer(Modifier.height(10.dp))
  OutlinedTextField(
    value = color,
    onValueChange = { color = it },
    placeholder = { Text("Cor (ex: Branco)") },
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )
  Spacer(Modifier.height(10.dp))
  OutlinedTextField(
    value = plate,
    onValueChange = { plate = it },
    placeholder = { Text("Placa (ex: 7XYZ890)") },
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )
  Spacer(Modifier.height(18.dp))
  Button(
    onClick = {
      if (name.isNotBlank()) {
        viewModel.addNewDriver(name, model.ifBlank { "Sedan" }, color.ifBlank { "Prata" }, plate.ifBlank { "3ABC123" }, 4.95)
      }
    },
    colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().height(52.dp),
  ) {
    Text("Salvar Motorista", style = MaterialTheme.typography.titleMedium)
  }
}

@Composable
private fun AddRideSheet(viewModel: UberViewModel) {
  var destName by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var priceStr by remember { mutableStateOf("") }
  var carLabel by remember { mutableStateOf("UberX") }

  Text("Cadastrar Nova Corrida / Rota", style = MaterialTheme.typography.headlineSmall)
  Spacer(Modifier.height(14.dp))
  OutlinedTextField(
    value = destName,
    onValueChange = { destName = it },
    placeholder = { Text("Destino (ex: Golden Gate Bridge)") },
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )
  Spacer(Modifier.height(10.dp))
  OutlinedTextField(
    value = address,
    onValueChange = { address = it },
    placeholder = { Text("Endereço (ex: Lincoln Blvd)") },
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )
  Spacer(Modifier.height(10.dp))
  OutlinedTextField(
    value = priceStr,
    onValueChange = { priceStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
    placeholder = { Text("Preço em USD (ex: 22.50)") },
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )
  Spacer(Modifier.height(18.dp))
  Button(
    onClick = {
      val price = priceStr.toDoubleOrNull() ?: 19.99
      if (destName.isNotBlank()) {
        viewModel.addNewRide(destName, address.ifBlank { "San Francisco" }, price, carLabel)
      }
    },
    colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().height(52.dp),
  ) {
    Text("Cadastrar Corrida", style = MaterialTheme.typography.titleMedium)
  }
}

@Composable
private fun BecomeDriverCheckoutSheet(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
  val pixKey = "r.tobias@hotmail.com.br"
  var userPhoneInput by remember(uiState.rider.phone) { mutableStateOf(uiState.rider.phone) }
  var copiedToast by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = "Ser Motorista (30 Dias)",
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = "Plano mensal de R$ 50,00 sem intermediários e sem taxas por corrida. Como não usamos gateway de pagamento, o PIX vai direto ao administrador que confere e libera sua conta no app.",
      style = MaterialTheme.typography.bodyMedium,
      color = UberColors.SecondaryText,
    )
    Spacer(Modifier.height(14.dp))

    Surface(
      color = UberColors.SelectedRow,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Check, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(6.dp))
          Text("Plano Motorista: R$ 50,00 / 30 dias", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Text("• Rodadas ilimitadas sem taxas de aplicativo\n• Seu valor por km customizado\n• Contato direto com seus clientes amigos", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
      }
    }

    Spacer(Modifier.height(14.dp))
    Text("Dados para Pagamento PIX", style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(6.dp))

    Surface(
      color = UberColors.SelectedRow,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Chave PIX (E-mail):", style = MaterialTheme.typography.labelSmall, color = UberColors.SecondaryText)
            Text(pixKey, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
            Spacer(Modifier.height(2.dp))
            Text("Titular: Raul Tobias", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
          }
          Button(
            onClick = {
              clipboard.setText(AnnotatedString(pixKey))
              copiedToast = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (copiedToast) "Copiado!" else "Copiar", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }

    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
      value = userPhoneInput,
      onValueChange = { userPhoneInput = it },
      label = { Text("Seu WhatsApp com DDD * (obrigatório)") },
      placeholder = { Text("Ex: 41999990000") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("become_driver_phone_input"),
    )

    if (uiState.driverPixRequestNotice != null) {
      val isError = uiState.driverPixRequestNotice.startsWith("Obrigatório")
      Spacer(Modifier.height(10.dp))
      Surface(
        color = (if (isError) UberColors.ErrorRed else UberColors.EcoGreen).copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = uiState.driverPixRequestNotice,
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = if (isError) UberColors.ErrorRed else UberColors.EcoGreen,
          modifier = Modifier.padding(12.dp),
        )
      }
    }

    Spacer(Modifier.height(12.dp))
    PaymentIntermediaryNotice(compact = true)
    Spacer(Modifier.height(12.dp))

    // WhatsApp receipt button
    OutlinedButton(
      onClick = {
        val userEmail = uiState.rider.email.ifBlank { uiState.currentUserEmail }
        val userName = uiState.rider.name.ifBlank { "Passageiro" }
        val msg = "Olá Raul! Realizei o PIX de R$ 50,00 para ativar o plano de motorista Mytinhos (30 dias).\n\n• Minha Conta/E-mail: $userEmail\n• Nome: $userName\n• WhatsApp: $userPhoneInput\n\nSegue em anexo o comprovante para conferência no banco e liberação!"
        val encoded = java.net.URLEncoder.encode(msg, "UTF-8")
        val url = "https://api.whatsapp.com/send?text=$encoded"
        try {
          context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
        } catch (_: Exception) {}
      },
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_send_pix_comprovante_whatsapp"),
    ) {
      Text("📱 Enviar Comprovante no WhatsApp do Admin", style = MaterialTheme.typography.labelLarge, color = UberColors.Black)
    }

    Spacer(Modifier.height(8.dp))

    // App notification button
    Button(
      onClick = { viewModel.requestDriverActivationViaPix(userPhoneInput) },
      colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_become_driver_button"),
    ) {
      Text("Já Fiz o PIX - Solicitar Liberação no App", style = MaterialTheme.typography.labelLarge)
    }
  }
}
