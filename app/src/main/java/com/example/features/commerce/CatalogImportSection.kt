package com.example.features.commerce

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.components.CommercePhoto
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

@Composable
fun CatalogImportPanel(
  uiState: UberUiState,
  viewModel: UberViewModel,
  defaultItemType: String,
  onDismiss: () -> Unit,
) {
  var platform by remember { mutableStateOf("iFood") }
  var importMode by remember { mutableIntStateOf(0) } // 0 = Link, 1 = Paste text / JSON
  var urlInput by remember { mutableStateOf("") }
  var rawTextInput by remember { mutableStateOf("") }

  Surface(
    color = UberColors.White,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.5.dp, UberColors.FoodRed.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth().testTag("catalog_import_panel"),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(UberColors.FoodRedSoft),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = UberColors.FoodRed, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Importar Catálogo",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
          Text(
            text = "Traga seus pratos, preços e fotos do iFood ou 99Food",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )
        }
        IconButton(onClick = {
          viewModel.clearCatalogImportPreview()
          onDismiss()
        }) {
          Icon(Icons.Filled.Close, contentDescription = "Fechar importador", tint = UberColors.SecondaryText)
        }
      }

      Spacer(Modifier.height(10.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("iFood", "99Food", "Outro Cardápio").forEach { src ->
          val selected = platform == src
          Surface(
            color = if (selected) UberColors.FoodRed else UberColors.SelectedRow,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { platform = src },
          ) {
            Text(
              text = src,
              color = if (selected) UberColors.White else UberColors.Black,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            )
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(0 to "Via Link da Loja", 1 to "Colar Texto / JSON").forEach { (idx, label) ->
          val selected = importMode == idx
          Surface(
            color = if (selected) UberColors.Black else UberColors.SelectedRow,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .clickable { importMode = idx }
              .testTag("importer_mode_$idx"),
          ) {
            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) UberColors.White else UberColors.Black,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      if (importMode == 0) {
        OutlinedTextField(
          value = urlInput,
          onValueChange = { urlInput = it },
          label = { Text("Link da loja no $platform") },
          placeholder = {
            Text(
              if (platform == "99Food") "https://www.99app.com/food/..." else "https://www.ifood.com.br/delivery/...",
            )
          },
          leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("importer_url_input"),
        )
        Spacer(Modifier.height(8.dp))
        Button(
          onClick = { viewModel.importCatalogFromUrl(urlInput, platform) },
          enabled = !uiState.isImportingCatalog && urlInput.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.FoodRed, contentColor = UberColors.White),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("importer_fetch_url_button"),
        ) {
          if (uiState.isImportingCatalog) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = UberColors.White, strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("Buscando cardápio...")
          } else {
            Text("Buscar Cardápio pelo Link")
          }
        }
      } else {
        Text(
          text = "Cole o texto copiado da página do $platform (ou JSON exportado). Ex:\nLanches:\nX-Bacon Artesanal - Pão brioche e bacon - R$ 32,90",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
          value = rawTextInput,
          onValueChange = { rawTextInput = it },
          label = { Text("Cardápio ou JSON do $platform") },
          minLines = 4,
          maxLines = 8,
          modifier = Modifier.fillMaxWidth().testTag("importer_paste_input"),
        )
        Spacer(Modifier.height(8.dp))
        Button(
          onClick = { viewModel.parsePastedCatalog(rawTextInput, platform) },
          enabled = rawTextInput.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("importer_parse_text_button"),
        ) {
          Text("Analisar Itens")
        }
      }

      if (uiState.catalogImportError != null) {
        Spacer(Modifier.height(10.dp))
        Surface(
          color = UberColors.ErrorRed.copy(alpha = 0.10f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(
              text = uiState.catalogImportError,
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.ErrorRed,
            )
            if (importMode == 0) {
              TextButton(
                onClick = { importMode = 1 },
                contentPadding = PaddingValues(0.dp),
              ) {
                Text("Colar texto/JSON manualmente →", color = UberColors.FoodRed)
              }
            }
          }
        }
      }

      val preview = uiState.catalogImportResult
      if (preview != null && preview.items.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = UberColors.Divider)
        Spacer(Modifier.height(10.dp))

        val selectedCount = preview.items.count { it.selected }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${preview.items.size} itens encontrados (${preview.sourceLabel})",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            if (preview.storeName.isNotBlank()) {
              Text("Loja detectada: ${preview.storeName}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
            }
          }
          TextButton(onClick = { viewModel.setAllImportedItemsSelected(selectedCount < preview.items.size) }) {
            Text(if (selectedCount < preview.items.size) "Marcar todos" else "Desmarcar")
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          preview.items.forEach { item ->
            Surface(
              color = if (item.selected) UberColors.SelectedRow else UberColors.White,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, UberColors.Divider),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { viewModel.toggleImportedItemSelection(item.tempId) },
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Checkbox(
                  checked = item.selected,
                  onCheckedChange = { viewModel.toggleImportedItemSelection(item.tempId) },
                  colors = CheckboxDefaults.colors(checkedColor = UberColors.FoodRed),
                )
                CommercePhoto(
                  imageUrl = item.imageUrl,
                  contentDescription = item.name,
                  modifier = Modifier.size(50.dp).clip(RoundedCornerShape(10.dp)).background(UberColors.White),
                  fallback = {
                    Icon(Icons.Filled.Fastfood, contentDescription = null, tint = UberColors.SecondaryText, modifier = Modifier.size(22.dp))
                  },
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  if (item.categoryName.isNotBlank()) {
                    Text(
                      text = item.categoryName,
                      style = MaterialTheme.typography.labelSmall,
                      color = UberColors.FoodRed,
                    )
                  }
                  Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = UberColors.Black,
                  )
                  if (item.description.isNotBlank()) {
                    Text(
                      text = item.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = UberColors.SecondaryText,
                      maxLines = 2,
                    )
                  }
                }
                Spacer(Modifier.width(6.dp))
                Text(
                  text = formatBrl(item.priceBrl),
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = UberColors.EcoGreen,
                )
              }
            }
          }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(
            onClick = { viewModel.clearCatalogImportPreview() },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
          ) {
            Text("Limpar", color = UberColors.Black)
          }
          Button(
            onClick = { viewModel.commitImportedCatalog(defaultItemType) },
            enabled = selectedCount > 0 && !uiState.isSavingCommerce,
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1.6f).heightIn(min = 48.dp).testTag("commerce_confirm_import_button"),
          ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Importar ($selectedCount)")
          }
        }
      }
    }
  }
}
