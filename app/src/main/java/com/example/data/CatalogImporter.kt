package com.example.data

import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ImportedCatalogItem(
  val tempId: String,
  val name: String,
  val description: String,
  val priceBrl: Double,
  val categoryName: String,
  val imageUrl: String = "",
  val selected: Boolean = true,
)

data class ImportedCatalogResult(
  val sourceLabel: String,
  val storeName: String = "",
  val storeBannerUrl: String = "",
  val storeLogoUrl: String = "",
  val items: List<ImportedCatalogItem> = emptyList(),
  val warning: String? = null,
)

object CatalogImporter {
  private val priceRegex = Regex("""(?:R\$\s*)?(\d{1,4}(?:[.,]\d{2}))""", RegexOption.IGNORE_CASE)
  private val nextDataRegex = Regex(
    """<script[^>]*id=["']__NEXT_DATA__["'][^>]*>(.*?)</script>""",
    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
  )
  private val jsonLdRegex = Regex(
    """<script[^>]*type=["']application/ld\+json["'][^>]*>(.*?)</script>""",
    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
  )
  private val ogTitleRegex = Regex(
    """<meta[^>]*property=["']og:title["'][^>]*content=["']([^"']+)["']""",
    RegexOption.IGNORE_CASE,
  )
  private val ogImageRegex = Regex(
    """<meta[^>]*property=["']og:image["'][^>]*content=["']([^"']+)["']""",
    RegexOption.IGNORE_CASE,
  )

  suspend fun importFromUrl(
    rawUrl: String,
    sourceHint: String = "iFood / 99Food",
  ): Result<ImportedCatalogResult> = withContext(Dispatchers.IO) {
    val cleanUrl = rawUrl.trim()
    if (!cleanUrl.startsWith("http://", ignoreCase = true) && !cleanUrl.startsWith("https://", ignoreCase = true)) {
      return@withContext Result.failure(IllegalArgumentException("Informe um link completo começando com https://"))
    }
    try {
      val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 12_000
        readTimeout = 12_000
        instanceFollowRedirects = true
        setRequestProperty(
          "User-Agent",
          "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
        )
        setRequestProperty("Accept", "text/html,application/json,application/xhtml+xml,*/*")
        setRequestProperty("Accept-Language", "pt-BR,pt;q=0.9,en-US;q=0.8")
      }
      val status = conn.responseCode
      val body = try {
        val stream = if (status in 200..299) conn.inputStream else conn.errorStream
        stream?.bufferedReader()?.use { it.readText() }.orEmpty()
      } finally {
        conn.disconnect()
      }
      if (status !in 200..299) {
        return@withContext Result.failure(
          IllegalStateException(
            "O site retornou bloqueio HTTP $status. Dica: copie o cardápio ou JSON no iFood/99Food e cole na aba \"Colar Cardápio / JSON\".",
          ),
        )
      }
      val detectedSource = when {
        cleanUrl.contains("ifood", ignoreCase = true) -> "iFood"
        cleanUrl.contains("99", ignoreCase = true) || cleanUrl.contains("didi", ignoreCase = true) -> "99Food"
        else -> sourceHint
      }
      val parsed = parseHtmlOrJsonCatalog(body, detectedSource)
      if (parsed.items.isEmpty()) {
        return@withContext Result.failure(
          IllegalStateException(
            "Não encontramos itens públicos direto no link (o site pode carregar via proteção anti-robô). Use a aba \"Colar Cardápio / JSON\" para importar em segundos.",
          ),
        )
      }
      Result.success(parsed)
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException(
          "Falha ao acessar o link (${e.localizedMessage ?: "erro de conexão"}). Você pode colar o texto ou JSON do cardápio na aba ao lado.",
        ),
      )
    }
  }

  fun parseHtmlOrJsonCatalog(rawBody: String, sourceLabel: String = "iFood / 99Food"): ImportedCatalogResult {
    val trimmed = rawBody.trim()
    if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
      return parseJsonCatalog(trimmed, sourceLabel)
    }

    var storeName = ogTitleRegex.find(rawBody)?.groupValues?.getOrNull(1)?.trim().orEmpty()
      .replace(" - iFood", "", ignoreCase = true)
      .replace(" | iFood", "", ignoreCase = true)
      .replace(" - 99Food", "", ignoreCase = true)
      .trim()
    val ogImage = ogImageRegex.find(rawBody)?.groupValues?.getOrNull(1)?.trim().orEmpty()

    val collectedItems = mutableListOf<ImportedCatalogItem>()
    var bannerUrl = ogImage
    var logoUrl = ""

    nextDataRegex.find(rawBody)?.groupValues?.getOrNull(1)?.let { nextJson ->
      val nextResult = parseJsonCatalog(nextJson, sourceLabel)
      if (nextResult.storeName.isNotBlank()) storeName = nextResult.storeName
      if (nextResult.storeBannerUrl.isNotBlank()) bannerUrl = nextResult.storeBannerUrl
      if (nextResult.storeLogoUrl.isNotBlank()) logoUrl = nextResult.storeLogoUrl
      collectedItems.addAll(nextResult.items)
    }

    if (collectedItems.isEmpty()) {
      jsonLdRegex.findAll(rawBody).forEach { match ->
        val jsonLd = match.groupValues.getOrNull(1)?.trim().orEmpty()
        if (jsonLd.isNotBlank()) {
          val res = parseJsonCatalog(jsonLd, sourceLabel)
          if (storeName.isBlank() && res.storeName.isNotBlank()) storeName = res.storeName
          collectedItems.addAll(res.items)
        }
      }
    }

    val deduped = deduplicateItems(collectedItems)
    return ImportedCatalogResult(
      sourceLabel = sourceLabel,
      storeName = storeName,
      storeBannerUrl = bannerUrl,
      storeLogoUrl = logoUrl,
      items = deduped,
      warning = if (deduped.isEmpty()) "Nenhum item detectado automaticamente neste HTML." else null,
    )
  }

  fun parseRawCatalogInput(rawInput: String, sourceHint: String = "iFood / 99Food"): ImportedCatalogResult {
    val trimmed = rawInput.trim()
    if (trimmed.isBlank()) {
      return ImportedCatalogResult(
        sourceLabel = sourceHint,
        warning = "Cole o texto do cardápio, JSON ou link da sua loja antes de analisar.",
      )
    }
    if (trimmed.startsWith("{") || trimmed.startsWith("[") || trimmed.contains("__NEXT_DATA__")) {
      return parseHtmlOrJsonCatalog(trimmed, sourceHint)
    }
    return parsePastedMenuText(trimmed, sourceHint)
  }

  fun parseJsonCatalog(rawJson: String, sourceLabel: String = "iFood / 99Food"): ImportedCatalogResult {
    val items = mutableListOf<ImportedCatalogItem>()
    var storeName = ""
    var bannerUrl = ""
    var logoUrl = ""

    fun walk(node: Any?, currentCategory: String) {
      when (node) {
        is JSONArray -> {
          for (i in 0 until node.length()) {
            walk(node.opt(i), currentCategory)
          }
        }
        is JSONObject -> {
          if (storeName.isBlank()) {
            val candidateStore = node.optString("restaurantName")
              .ifBlank { node.optString("merchantName") }
              .ifBlank { node.optString("storeName") }
              .ifBlank {
                if (node.has("menu") || node.has("categories") || node.optString("@type").equals("Restaurant", true)) {
                  node.optString("name")
                } else ""
              }
            if (candidateStore.isNotBlank()) storeName = candidateStore.trim()
          }
          if (logoUrl.isBlank()) {
            val logoCandidate = node.optString("logo")
              .ifBlank { node.optString("avatar") }
              .ifBlank { if (node.has("menu") || node.has("categories")) node.optString("logoUrl") else "" }
            if (logoCandidate.isNotBlank()) logoUrl = normalizeImageUrl(logoCandidate, sourceLabel)
          }
          if (bannerUrl.isBlank()) {
            val bannerCandidate = node.optString("coverImage")
              .ifBlank { node.optString("bannerUrl") }
              .ifBlank { node.optString("headerImage") }
              .ifBlank { node.optString("cover") }
            if (bannerCandidate.isNotBlank()) bannerUrl = normalizeImageUrl(bannerCandidate, sourceLabel)
          }

          // Category container objects (iFood menu[] -> { name, itens[] }, 99Food categories[] -> { name, items[]/dishList[] })
          val catItemsArray =
            node.optJSONArray("itens")
              ?: node.optJSONArray("items")
              ?: node.optJSONArray("dishList")
              ?: node.optJSONArray("itemList")
              ?: node.optJSONArray("hasMenuItem")
              ?: node.optJSONArray("products")

          val objCatName = node.optString("name")
            .ifBlank { node.optString("categoryName") }
            .ifBlank { node.optString("title") }
            .trim()

          if (catItemsArray != null && catItemsArray.length() > 0) {
            val section = objCatName.ifBlank { currentCategory }
            for (i in 0 until catItemsArray.length()) {
              val child = catItemsArray.opt(i)
              if (child is JSONObject) {
                extractSingleItem(child, section, sourceLabel)?.let { items.add(it) }
              }
              walk(child, section)
            }
          } else {
            extractSingleItem(node, currentCategory, sourceLabel)?.let { items.add(it) }
          }

          val keys = node.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            if (k in listOf("itens", "items", "dishList", "itemList", "hasMenuItem", "products")) continue
            val child = node.opt(k)
            if (child is JSONObject || child is JSONArray) {
              val nextCat = if (k in listOf("menu", "categories", "hasMenuSection")) currentCategory else currentCategory
              walk(child, nextCat)
            }
          }
        }
      }
    }

    try {
      val trimmed = rawJson.trim()
      val root: Any = if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed)
      walk(root, "Cardápio")
    } catch (e: Exception) {
      return ImportedCatalogResult(
        sourceLabel = sourceLabel,
        warning = "JSON inválido: ${e.localizedMessage ?: "verifique a formatação."}",
      )
    }

    val deduped = deduplicateItems(items)
    return ImportedCatalogResult(
      sourceLabel = sourceLabel,
      storeName = storeName,
      storeBannerUrl = bannerUrl,
      storeLogoUrl = logoUrl,
      items = deduped,
      warning = if (deduped.isEmpty()) "Nenhum item com nome e preço encontrado no JSON." else null,
    )
  }

  private fun extractSingleItem(
    obj: JSONObject,
    currentCategory: String,
    sourceLabel: String,
  ): ImportedCatalogItem? {
    // Ignore category containers or restaurant root wrappers
    if (obj.has("itens") || obj.has("items") || obj.has("dishList") || obj.has("menu") || obj.has("categories")) {
      return null
    }
    // iFood uses `description` as the dish title and `details` as subtitle, OR `name` + `description`
    val hasExplicitName = obj.optString("name").isNotBlank() || obj.optString("title").isNotBlank() || obj.optString("dishName").isNotBlank()
    val rawTitle = when {
      hasExplicitName -> obj.optString("name").ifBlank { obj.optString("title") }.ifBlank { obj.optString("dishName") }
      obj.has("unitPrice") || obj.has("unitMinPrice") -> obj.optString("description")
      else -> ""
    }.trim()

    if (rawTitle.isBlank() || rawTitle.length > 120) return null

    val rawDesc = when {
      hasExplicitName -> obj.optString("details").ifBlank { obj.optString("description") }.ifBlank { obj.optString("subtitle") }
      else -> obj.optString("details").ifBlank { obj.optString("subtitle") }
    }.trim()

    val priceValue = extractPriceFromJson(obj) ?: return null
    val rawImg = obj.optString("logoUrl")
      .ifBlank { obj.optString("imageUrl") }
      .ifBlank { obj.optString("image") }
      .ifBlank { obj.optString("photo") }
      .ifBlank { obj.optString("thumbnail") }
      .ifBlank { obj.optString("picUrl") }

    val catName = obj.optString("categoryName")
      .ifBlank { obj.optString("category") }
      .ifBlank { currentCategory }
      .trim()
      .ifBlank { "Cardápio" }

    return ImportedCatalogItem(
      tempId = "imp_${rawTitle.hashCode()}_${priceValue}_${itemsSafeHash(catName)}",
      name = rawTitle.take(100),
      description = if (rawDesc == rawTitle) "" else rawDesc.take(240),
      priceBrl = priceValue,
      categoryName = catName.take(60),
      imageUrl = normalizeImageUrl(rawImg, sourceLabel),
      selected = true,
    )
  }

  private fun extractPriceFromJson(obj: JSONObject): Double? {
    val decimalKeys = listOf("unitPrice", "unitMinPrice", "priceBrl", "price", "value", "promotionalPrice")
    for (key in decimalKeys) {
      if (obj.has(key) && !obj.isNull(key)) {
        val raw = obj.opt(key)
        when (raw) {
          is Number -> {
            val d = raw.toDouble()
            if (d >= 0.0) return d
          }
          is String -> {
            parsePriceString(raw)?.let { return it }
          }
        }
      }
    }
    val centsKeys = listOf("priceCents", "price_cents", "unitPriceCents")
    for (key in centsKeys) {
      if (obj.has(key) && !obj.isNull(key)) {
        val cents = obj.optDouble(key, -1.0)
        if (cents >= 0.0) return cents / 100.0
      }
    }
    val offers = obj.optJSONObject("offers")
    if (offers != null) {
      return extractPriceFromJson(offers)
    }
    return null
  }

  fun parsePastedMenuText(rawText: String, sourceLabel: String = "iFood / 99Food"): ImportedCatalogResult {
    val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
    val items = mutableListOf<ImportedCatalogItem>()
    var currentCategory = "Cardápio"
    val pendingLines = mutableListOf<String>()
    var lastImageUrl = ""

    for (line in lines) {
      // Check if line is purely an image URL
      if ((line.startsWith("http://", true) || line.startsWith("https://", true)) &&
        !line.contains(" ")
      ) {
        if (items.isNotEmpty() && items.last().imageUrl.isBlank()) {
          val last = items.removeAt(items.lastIndex)
          items.add(last.copy(imageUrl = line))
        } else {
          lastImageUrl = line
        }
        continue
      }

      // Skip common web UI noise words
      val lower = line.lowercase(Locale.getDefault())
      if (lower in listOf("adicionar", "ver mais", "entrega grátis", "mais pedidos", "novidade")) {
        continue
      }

      val priceMatch = priceRegex.find(line)
      if (priceMatch != null) {
        val price = parsePriceString(priceMatch.groupValues[1]) ?: continue
        val textBeforePrice = line.substring(0, priceMatch.range.first)
          .replace(Regex("""(?i)\ba partir de\b"""), "")
          .trim(' ', '-', '–', ':', '•', '|')

        if (textBeforePrice.length >= 2) {
          // Single-line item: "X-Salada - Pão, carne, queijo - R$ 25,90"
          val parts = textBeforePrice.split(Regex("""\s+[-–|]\s+"""), limit = 2)
          val itemName = parts.first().trim()
          val itemDesc = if (parts.size > 1) parts[1].trim() else pendingLines.takeLast(1).joinToString(" ")
          pendingLines.clear()
          items.add(
            ImportedCatalogItem(
              tempId = "txt_${items.size}_${itemName.hashCode()}",
              name = itemName.take(100),
              description = itemDesc.take(240),
              priceBrl = price,
              categoryName = currentCategory,
              imageUrl = lastImageUrl,
              selected = true,
            ),
          )
          lastImageUrl = ""
        } else if (pendingLines.isNotEmpty()) {
          // Multi-line block copied from iFood / 99Food:
          // [Optional Category] -> Name -> Optional Description -> R$ Price
          val itemName: String
          val itemDesc: String
          if (pendingLines.size >= 3) {
            // Assume oldest short line was a section header if we have 3+ pending lines
            val maybeCat = pendingLines.first()
            if (maybeCat.length <= 36) {
              currentCategory = maybeCat.trimEnd(':')
              itemName = pendingLines[1]
              itemDesc = pendingLines.drop(2).joinToString(" · ")
            } else {
              itemName = pendingLines.first()
              itemDesc = pendingLines.drop(1).joinToString(" · ")
            }
          } else {
            itemName = pendingLines.first()
            itemDesc = pendingLines.drop(1).joinToString(" · ")
          }
          pendingLines.clear()
          items.add(
            ImportedCatalogItem(
              tempId = "txt_${items.size}_${itemName.hashCode()}",
              name = itemName.take(100),
              description = itemDesc.take(240),
              priceBrl = price,
              categoryName = currentCategory,
              imageUrl = lastImageUrl,
              selected = true,
            ),
          )
          lastImageUrl = ""
        }
      } else {
        // Explicit section header ending with ":" or starting with "#"
        if ((line.endsWith(":") || line.startsWith("#")) && line.length <= 48 && pendingLines.isEmpty()) {
          currentCategory = line.trim('#', ':', ' ').ifBlank { currentCategory }
        } else {
          pendingLines.add(line)
          // Keep buffer concise: if 3 lines accumulated without a price, first line is very likely a category header
          if (pendingLines.size > 3) {
            val popped = pendingLines.removeAt(0)
            if (popped.length <= 40) {
              currentCategory = popped.trimEnd(':')
            }
          }
        }
      }
    }

    val deduped = deduplicateItems(items)
    return ImportedCatalogResult(
      sourceLabel = sourceLabel,
      items = deduped,
      warning = if (deduped.isEmpty()) "Não identificamos itens com preço (ex: R$ 25,00). Confira se os preços estão no texto." else null,
    )
  }

  fun parsePriceString(raw: String): Double? {
    val cleaned = raw
      .replace("R$", "", ignoreCase = true)
      .replace(" ", "")
      .trim()
    val normalized = if (cleaned.contains(",") && cleaned.contains(".")) {
      // Brazilian thousands + decimal e.g. 1.250,50
      cleaned.replace(".", "").replace(",", ".")
    } else {
      cleaned.replace(",", ".")
    }
    return normalized.toDoubleOrNull()?.takeIf { it >= 0.0 }
  }

  private fun normalizeImageUrl(raw: String, sourceLabel: String): String {
    val clean = raw.trim()
    if (clean.isBlank()) return ""
    if (clean.startsWith("http://", true) || clean.startsWith("https://", true) || clean.startsWith("data:image", true)) {
      return clean
    }
    if (clean.startsWith("//")) return "https:$clean"
    if (sourceLabel.contains("iFood", ignoreCase = true) || clean.contains("/pratos/") || clean.endsWith(".jpg") || clean.endsWith(".png")) {
      val path = clean.trimStart('/')
      return if (path.startsWith("image/")) {
        "https://static.ifood-static.com.br/$path"
      } else {
        "https://static.ifood-static.com.br/image/upload/t_medium/pratos/$path"
      }
    }
    return ""
  }

  private fun deduplicateItems(items: List<ImportedCatalogItem>): List<ImportedCatalogItem> {
    val seen = HashSet<String>()
    return items.filter { item ->
      val key = "${item.name.lowercase(Locale.getDefault())}|${"%.2f".format(Locale.US, item.priceBrl)}"
      seen.add(key)
    }
  }

  private fun itemsSafeHash(text: String): Int = text.hashCode() and 0xFFFF
}
