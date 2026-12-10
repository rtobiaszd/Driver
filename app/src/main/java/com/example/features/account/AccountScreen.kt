package com.example.features.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.DriverAvatar
import com.example.model.ActiveSheetModal
import com.example.model.MainTab
import com.example.model.UserRole
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

private data class AccountRowItem(
  val title: String,
  val detail: String,
  val icon: ImageVector,
)

@Composable
fun AccountScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
) {
  val rows =
    listOf(
      AccountRowItem("Saved places", "Home: 742 Dolores St · Work: 505 Howard St", Icons.Filled.Bookmark),
      AccountRowItem("Family", "Manage family profiles & shared payment methods", Icons.Filled.Group),
      AccountRowItem("Messages", "Promotions, trip receipts, and safety updates", Icons.Filled.MailOutline),
      AccountRowItem("Privacy", "Location sharing and data preferences for Mia Chen", Icons.Filled.Lock),
      AccountRowItem("Settings", "San Francisco · US Units · Notifications enabled", Icons.Filled.Settings),
      AccountRowItem("Legal", "Terms of Service, Privacy Notice, and Licenses", Icons.Filled.Gavel),
    )

  LazyColumn(
    modifier = Modifier.fillMaxSize().background(UberColors.White).padding(contentPadding),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = uiState.rider.name,
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, letterSpacing = (-0.8).sp),
            color = UberColors.Black,
          )
          Spacer(Modifier.height(6.dp))
          Surface(
            color = UberColors.SelectedRow,
            shape = RoundedCornerShape(16.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Filled.Star, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
              Text(
                text = String.format("%.2f", uiState.rider.rating),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = UberColors.Black,
              )
            }
          }
        }
        DriverAvatar(usesMarcusPhoto = false, name = uiState.rider.name, size = 64.dp)
      }

      Spacer(Modifier.height(22.dp))

      // Help / Wallet / Activity tiles
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        AccountQuickTile(
          label = Brand.Copy.HELP,
          icon = Icons.AutoMirrored.Filled.HelpOutline,
          modifier = Modifier.weight(1f),
          onClick = {
            viewModel.openModal(
              ActiveSheetModal.AccountRowDetail(
                "Help",
                "24/7 trip support, lost item assistance, and fare reviews for San Francisco rides.",
              ),
            )
          },
        )
        AccountQuickTile(
          label = Brand.Copy.WALLET,
          icon = Icons.Filled.AccountBalanceWallet,
          modifier = Modifier.weight(1f),
          onClick = { viewModel.openModal(ActiveSheetModal.PaymentMethod) },
        )
        AccountQuickTile(
          label = Brand.Copy.ACTIVITY,
          icon = Icons.Filled.ReceiptLong,
          modifier = Modifier.weight(1f),
          onClick = { viewModel.selectTab(MainTab.Activity) },
        )
      }

      Spacer(Modifier.height(18.dp))

      // Uber One card
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(16.dp),
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { viewModel.openModal(ActiveSheetModal.UberOnePromo) }
            .testTag("account_uber_one_card"),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(Brand.Copy.UBER_ONE, style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
            Spacer(Modifier.height(2.dp))
            Text(
              text = if (uiState.rider.uberOneActive) "Active · 6% ride credits" else "Try free for 4 weeks",
              style = MaterialTheme.typography.bodyMedium,
              color = UberColors.SecondaryText,
            )
          }
          Icon(Icons.Filled.Star, contentDescription = null, tint = UberColors.StarGold, modifier = Modifier.size(28.dp))
        }
      }

      Spacer(Modifier.height(14.dp))

      // Driver Admin card
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(16.dp),
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { viewModel.setUserRole(UserRole.DriverAdmin) }
            .testTag("account_driver_panel_card"),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Painel do Motorista (Sabrina)", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
            Spacer(Modifier.height(2.dp))
            Text(
              text = "Kwid BDB3C56 · Ver solicitações do WhatsApp",
              style = MaterialTheme.typography.bodyMedium,
              color = UberColors.SecondaryText,
            )
          }
          Icon(Icons.Filled.Settings, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(28.dp))
        }
      }

      Spacer(Modifier.height(14.dp))
    }

    items(rows) { row ->
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
              viewModel.openModal(ActiveSheetModal.AccountRowDetail(row.title, row.detail))
            }
            .padding(vertical = 15.dp, horizontal = 4.dp)
            .testTag("account_row_${row.title.lowercase().replace(" ", "_")}"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(row.icon, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(
          text = row.title,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
          color = UberColors.Black,
          modifier = Modifier.weight(1f),
        )
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = UberColors.SecondaryText)
      }
      HorizontalDivider(color = UberColors.Divider)
    }
  }
}

@Composable
private fun AccountQuickTile(
  label: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Column(
    modifier =
      modifier
        .height(84.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(UberColors.SelectedRow)
        .clickable(onClick = onClick)
        .padding(12.dp)
        .testTag("account_tile_${label.lowercase()}"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(icon, contentDescription = label, tint = UberColors.Black, modifier = Modifier.size(24.dp))
    Spacer(Modifier.height(8.dp))
    Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = UberColors.Black)
  }
}
