package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDataSource
import com.example.data.DemoScript
import com.example.data.DriverPreferences
import com.example.data.FixtureDataSource
import com.example.data.Routes
import com.example.model.ActiveSheetModal
import com.example.model.ChatMessage
import com.example.model.ContactPerson
import com.example.model.DriverInfo
import com.example.model.LatLng
import com.example.model.MainTab
import com.example.model.PastTrip
import com.example.model.Place
import com.example.model.RidePhase
import com.example.model.RideProduct
import com.example.model.Rider
import com.example.model.ServiceTile
import com.example.model.UserRole
import com.example.model.WhatsAppRideRequest
import com.example.data.Fixtures
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UberUiState(
  val rider: Rider,
  val activeTab: MainTab = MainTab.Home,
  val ridePhase: RidePhase = RidePhase.None,
  val places: List<Place> = emptyList(),
  val searchQuery: String = "",
  val stops: List<String> = emptyList(),
  val pickupTimeLabel: String = "Now",
  val riderTargetLabel: String = "For me",
  val paymentMethodLabel: String = "Visa •••• 4242",
  val selectedDestination: Place? = null,
  val activeRoutePoints: List<LatLng> = Routes.tripDoloresToFerryBuilding,
  val products: List<RideProduct> = emptyList(),
  val selectedProductId: String = DemoScript.UBERX_ID,
  val carPopGeneration: Int = 0,
  val hookScrollToIndex: Int? = null,
  val hookScrollTrigger: Int = 0,
  val approachProgress: Float = 0f,
  val driverArrived: Boolean = false,
  val arrivingMinutesLeft: Int = 3,
  val tripProgress: Float = 0f,
  val starRating: Int = 0,
  val selectedTipPreset: Int? = null,
  val customTipAmount: Double? = null,
  val pastTrips: List<PastTrip> = emptyList(),
  val services: List<ServiceTile> = emptyList(),
  val contacts: List<ContactPerson> = emptyList(),
  val sharedContactIds: Set<String> = emptySet(),
  val shareLinkCopied: Boolean = false,
  val chatMessages: List<ChatMessage> = emptyList(),
  val activeModal: ActiveSheetModal = ActiveSheetModal.None,
  val isHookModeRunning: Boolean = false,
  val userRole: UserRole = UserRole.DriverAdmin,
  val drivers: List<DriverInfo> = listOf(Fixtures.driverSabrina),
  val driverWhatsAppNumber: String = "5541999990191",
  val whatsAppRequests: List<WhatsAppRideRequest> = emptyList(),
) {
  val selectedProduct: RideProduct
    get() = products.firstOrNull { it.id == selectedProductId } ?: products.first()

  val filteredPlaces: List<Place>
    get() {
      val q = searchQuery.trim()
      if (q.isEmpty()) return places
      val matched = places.filter {
        it.name.contains(q, ignoreCase = true) || it.address.contains(q, ignoreCase = true)
      }
      val dynamicCustom = Place(
        id = "custom_${q.hashCode()}",
        name = q,
        address = "$q, Matinhos - PR",
        coordinate = LatLng(-25.8200 + (q.length % 7) * 0.0025, -48.5380 - (q.length % 7) * 0.0025),
        isRecent = true,
        category = "Endereço em Matinhos",
        defaultTripMinutes = 8 + (q.length % 10),
      )
      return if (matched.any { it.name.equals(q, ignoreCase = true) }) matched else listOf(dynamicCustom) + matched
    }

  val recentPlaces: List<Place>
    get() = places.filter { it.isRecent }
}

class UberViewModel @JvmOverloads constructor(
  application: Application,
  private val dataSource: AppDataSource = FixtureDataSource(),
) : AndroidViewModel(application) {

  private val initialDriver = DriverPreferences.getDriverInfo(application)
  private val initialPhone = DriverPreferences.getDriverPhone(application)

  private val _uiState =
    MutableStateFlow(
      UberUiState(
        rider = dataSource.getRider(),
        places = dataSource.getPlaces(),
        products = dataSource.getProducts().map { prod ->
          prod.copy(driver = initialDriver, blurb = "${initialDriver.vehicleModel} · Sem taxas")
        },
        pastTrips = dataSource.getPastTrips(),
        services = dataSource.getServices(),
        contacts = dataSource.getContacts(),
        chatMessages = emptyList(),
        drivers = listOf(initialDriver),
        driverWhatsAppNumber = initialPhone,
        whatsAppRequests = emptyList(),
      ),
    )
  val uiState: StateFlow<UberUiState> = _uiState.asStateFlow()

  private var flowJob: Job? = null
  private var hookJob: Job? = null

  fun selectTab(tab: MainTab) {
    _uiState.update { it.copy(activeTab = tab) }
  }

  fun setUserRole(role: UserRole) {
    _uiState.update { it.copy(userRole = role, activeModal = ActiveSheetModal.None) }
  }

  fun updateRiderProfile(name: String, email: String, phone: String, password: String = "") {
    _uiState.update { state ->
      state.copy(
        rider = state.rider.copy(name = name, email = email, phone = phone),
        paymentMethodLabel = "Pix Direto com a Sabrina (Sem Taxas)"
      )
    }
  }

  fun updateDriverProfile(name: String, phone: String, vehicle: String, plate: String) {
    val cleanPhone = phone.filter { it.isDigit() }
    DriverPreferences.saveDriver(getApplication(), name, cleanPhone, vehicle, plate)
    val updatedDriver = DriverPreferences.getDriverInfo(getApplication())
    _uiState.update { state ->
      val updatedProducts = state.products.map { prod ->
        prod.copy(
          driver = updatedDriver,
          blurb = "${updatedDriver.vehicleModel} · Sem taxas",
        )
      }
      state.copy(
        driverWhatsAppNumber = cleanPhone,
        drivers = listOf(updatedDriver) + state.drivers.filter { it.id != updatedDriver.id },
        products = updatedProducts,
      )
    }
  }

  fun updateDriverWhatsApp(number: String) {
    val clean = number.filter { it.isDigit() }
    val current = _uiState.value.selectedProduct.driver
    DriverPreferences.saveDriver(getApplication(), current.name, clean, current.vehicleModel, current.plate)
    _uiState.update { it.copy(driverWhatsAppNumber = clean) }
  }

  fun simulateTestWhatsAppRequest() {
    val testRequest = WhatsAppRideRequest(
      id = "wa_${System.currentTimeMillis()}",
      passengerName = "Passageiro Teste",
      passengerPhone = "(41) 99123-4567",
      origin = "Praia de Caiobá",
      destination = "Centro de Matinhos",
      priceFormatted = "R$ 15,00",
      timeLabel = "Agora",
    )
    _uiState.update { it.copy(whatsAppRequests = it.whatsAppRequests + testRequest) }
  }

  fun acceptWhatsAppRequest(request: WhatsAppRideRequest) {
    val newTrip = PastTrip(
      id = "trip_${System.currentTimeMillis()}",
      destinationId = "wa_dest_${request.id}",
      destinationName = request.destination,
      destinationAddress = request.origin,
      dateLabel = "WhatsApp · ${request.timeLabel}",
      priceFormatted = request.priceFormatted,
      carLabel = "Kwid BDB3C56 (${request.passengerName})",
      routePoints = Routes.tripDoloresToFerryBuilding,
    )
    _uiState.update { state ->
      state.copy(
        whatsAppRequests = state.whatsAppRequests.filter { it.id != request.id },
        pastTrips = listOf(newTrip) + state.pastTrips,
      )
    }
  }

  fun addNewDriver(name: String, vehicleModel: String, vehicleColor: String, plate: String, rating: Double) {
    val newDriver = com.example.model.DriverInfo(
      id = "drv_${System.currentTimeMillis()}",
      name = name,
      rating = rating,
      vehicleModel = vehicleModel,
      vehicleColor = vehicleColor,
      plate = plate,
      isTopRated = true,
      usesMarcusPhoto = false,
    )
    _uiState.update { state ->
      state.copy(
        drivers = state.drivers + newDriver,
        activeModal = ActiveSheetModal.None,
      )
    }
  }

  fun addNewRide(destinationName: String, address: String, price: Double, carLabel: String) {
    val newTrip = PastTrip(
      id = "trip_${System.currentTimeMillis()}",
      destinationId = "custom_${System.currentTimeMillis()}",
      destinationName = destinationName,
      destinationAddress = address,
      dateLabel = "Just added",
      priceFormatted = "$" + String.format("%.2f", price),
      carLabel = carLabel,
      routePoints = Routes.tripDoloresToFerryBuilding,
    )
    _uiState.update { state ->
      state.copy(
        pastTrips = listOf(newTrip) + state.pastTrips,
        activeModal = ActiveSheetModal.None,
      )
    }
  }

  fun openWhereTo(initialQuery: String = "") {
    cancelJobs()
    _uiState.update {
      it.copy(
        ridePhase = RidePhase.WhereTo,
        searchQuery = initialQuery,
        activeModal = ActiveSheetModal.None,
      )
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun addStop() {
    _uiState.update { state ->
      if (state.stops.size >= 2) state
      else state.copy(stops = state.stops + "")
    }
  }

  fun updateStop(index: Int, value: String) {
    _uiState.update { state ->
      val updated = state.stops.toMutableList()
      if (index in updated.indices) updated[index] = value
      state.copy(stops = updated)
    }
  }

  fun removeStop(index: Int) {
    _uiState.update { state ->
      val updated = state.stops.toMutableList()
      if (index in updated.indices) updated.removeAt(index)
      state.copy(stops = updated)
    }
  }

  fun selectDestination(place: Place) {
    cancelJobs()
    val route = Routes.routeForDestination(place.id, place.coordinate)
    _uiState.update {
      it.copy(
        selectedDestination = place,
        activeRoutePoints = route,
        ridePhase = RidePhase.ChooseRide,
        selectedProductId = DemoScript.UBERX_ID,
        carPopGeneration = it.carPopGeneration + 1,
        hookScrollToIndex = null,
        activeModal = ActiveSheetModal.None,
        isHookModeRunning = false,
      )
    }
  }

  fun closeRideFlowToHome() {
    cancelJobs()
    _uiState.update {
      it.copy(
        ridePhase = RidePhase.None,
        activeModal = ActiveSheetModal.None,
        isHookModeRunning = false,
      )
    }
  }

  fun goBackFromRideStep() {
    cancelJobs()
    _uiState.update { state ->
      when (state.ridePhase) {
        RidePhase.WhereTo -> state.copy(ridePhase = RidePhase.None)
        RidePhase.ChooseRide -> state.copy(ridePhase = RidePhase.WhereTo)
        RidePhase.ConfirmPickup -> state.copy(ridePhase = RidePhase.ChooseRide)
        RidePhase.FindingRide -> state.copy(ridePhase = RidePhase.ChooseRide)
        RidePhase.DriverArriving -> state.copy(ridePhase = RidePhase.None)
        RidePhase.OnTrip -> state.copy(ridePhase = RidePhase.None)
        RidePhase.RateTrip -> state.copy(ridePhase = RidePhase.None)
        RidePhase.None -> state
      }
    }
  }

  fun selectProduct(productId: String) {
    _uiState.update { state ->
      if (state.selectedProductId == productId) state
      else state.copy(
        selectedProductId = productId,
        carPopGeneration = state.carPopGeneration + 1,
      )
    }
  }

  fun proceedToConfirmPickup() {
    _uiState.update { it.copy(ridePhase = RidePhase.ConfirmPickup) }
  }

  fun confirmPickupAndFindDriver() {
    cancelJobs()
    _uiState.update {
      it.copy(
        ridePhase = RidePhase.FindingRide,
        approachProgress = 0f,
        driverArrived = false,
        tripProgress = 0f,
      )
    }
    flowJob = viewModelScope.launch {
      delay(DemoScript.NORMAL_FINDING_DURATION_MS)
      startDriverArriving(durationMs = DemoScript.NORMAL_APPROACH_DURATION_MS)
    }
  }

  private fun startDriverArriving(durationMs: Long) {
    val startEta = _uiState.value.selectedProduct.etaMinutes.coerceAtLeast(1)
    _uiState.update {
      it.copy(
        ridePhase = RidePhase.DriverArriving,
        approachProgress = 0f,
        driverArrived = false,
        arrivingMinutesLeft = startEta,
      )
    }
    flowJob = viewModelScope.launch {
      val frameMs = 16L
      val startTime = System.currentTimeMillis()
      while (true) {
        val elapsed = System.currentTimeMillis() - startTime
        val p = (elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        val remainingMin =
          when {
            p >= 1f -> 0
            p >= 0.66f -> 1
            p >= 0.33f -> (startEta - 1).coerceAtLeast(1)
            else -> startEta
          }
        _uiState.update {
          it.copy(
            approachProgress = p,
            arrivingMinutesLeft = remainingMin,
            driverArrived = p >= 1f,
          )
        }
        if (p >= 1f) break
        delay(frameMs)
      }
    }
  }

  fun startOnTrip() {
    cancelJobs()
    _uiState.update {
      it.copy(
        ridePhase = RidePhase.OnTrip,
        tripProgress = 0f,
        activeModal = ActiveSheetModal.None,
      )
    }
    flowJob = viewModelScope.launch {
      val frameMs = 16L
      val startTime = System.currentTimeMillis()
      val duration = DemoScript.NORMAL_TRIP_DURATION_MS
      while (true) {
        val elapsed = System.currentTimeMillis() - startTime
        val p = (elapsed.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        _uiState.update { it.copy(tripProgress = p) }
        if (p >= 1f) break
        delay(frameMs)
      }
      delay(400L)
      completeTripToRate()
    }
  }

  fun completeTripToRate() {
    cancelJobs()
    _uiState.update {
      it.copy(
        ridePhase = RidePhase.RateTrip,
        starRating = 0,
        selectedTipPreset = null,
        customTipAmount = null,
        activeModal = ActiveSheetModal.None,
      )
    }
  }

  fun setStarRating(stars: Int) {
    _uiState.update { it.copy(starRating = stars.coerceIn(1, 5)) }
  }

  fun selectTipPreset(amount: Int) {
    _uiState.update { state ->
      val next = if (state.selectedTipPreset == amount) null else amount
      state.copy(selectedTipPreset = next, customTipAmount = null)
    }
  }

  fun setCustomTip(amount: Double) {
    _uiState.update {
      it.copy(
        customTipAmount = amount.coerceAtLeast(0.0),
        selectedTipPreset = null,
        activeModal = ActiveSheetModal.None,
      )
    }
  }

  fun submitRating() {
    val state = _uiState.value
    val dest = state.selectedDestination
    val prod = state.selectedProduct
    val tip = state.customTipAmount ?: (state.selectedTipPreset?.toDouble() ?: 0.0)
    val totalStr = "$" + String.format("%.2f", prod.priceUsd + tip)
    val newPastTrip =
      if (dest != null) {
        PastTrip(
          id = "trip_${System.currentTimeMillis()}",
          destinationId = dest.id,
          destinationName = dest.name,
          destinationAddress = dest.address.substringBefore(","),
          dateLabel = "Just now",
          priceFormatted = totalStr,
          carLabel = prod.name,
          routePoints = state.activeRoutePoints,
        )
      } else null

    cancelJobs()
    _uiState.update { cur ->
      cur.copy(
        ridePhase = RidePhase.None,
        activeTab = MainTab.Home,
        pastTrips = if (newPastTrip != null) listOf(newPastTrip) + cur.pastTrips else cur.pastTrips,
        starRating = 0,
        selectedTipPreset = null,
        customTipAmount = null,
        activeModal = ActiveSheetModal.None,
        isHookModeRunning = false,
      )
    }
  }

  fun setPickupTime(label: String) {
    _uiState.update { it.copy(pickupTimeLabel = label, activeModal = ActiveSheetModal.None) }
  }

  fun setRiderTarget(label: String) {
    _uiState.update { it.copy(riderTargetLabel = label, activeModal = ActiveSheetModal.None) }
  }

  fun setPaymentMethod(label: String) {
    _uiState.update { it.copy(paymentMethodLabel = label, activeModal = ActiveSheetModal.None) }
  }

  fun toggleUberOne() {
    _uiState.update { state ->
      state.copy(
        rider = state.rider.copy(uberOneActive = !state.rider.uberOneActive),
        activeModal = ActiveSheetModal.None,
      )
    }
  }

  fun sendChatMessage(text: String) {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return
    val msg =
      ChatMessage(
        id = "m_${System.currentTimeMillis()}",
        text = trimmed,
        fromRider = true,
        timeLabel = "Now",
      )
    _uiState.update { it.copy(chatMessages = it.chatMessages + msg) }
  }

  fun toggleShareContact(contactId: String) {
    _uiState.update { state ->
      val next = state.sharedContactIds.toMutableSet()
      if (!next.add(contactId)) next.remove(contactId)
      state.copy(sharedContactIds = next)
    }
  }

  fun markLinkCopied() {
    _uiState.update { it.copy(shareLinkCopied = true) }
  }

  fun openModal(modal: ActiveSheetModal) {
    _uiState.update { it.copy(activeModal = modal, shareLinkCopied = false) }
  }

  fun closeModal() {
    _uiState.update { it.copy(activeModal = ActiveSheetModal.None) }
  }

  fun rebookPastTrip(trip: PastTrip) {
    val place =
      _uiState.value.places.firstOrNull { it.id == trip.destinationId }
        ?: Place(
          id = trip.destinationId,
          name = trip.destinationName,
          address = trip.destinationAddress,
          coordinate = trip.routePoints.lastOrNull() ?: Routes.doloresPickup,
          isRecent = true,
          category = "Recent",
          defaultTripMinutes = 15,
        )
    selectDestination(place)
  }

  fun resetToLaunch() {
    cancelJobs()
    _uiState.value =
      UberUiState(
        rider = dataSource.getRider(),
        places = dataSource.getPlaces(),
        products = dataSource.getProducts(),
        pastTrips = dataSource.getPastTrips(),
        services = dataSource.getServices(),
        contacts = dataSource.getContacts(),
        chatMessages =
          listOf(
            ChatMessage(
              id = "m_init",
              text = "On my way to Dolores St & 19th St!",
              fromRider = false,
              timeLabel = "Now",
            ),
          ),
      )
  }

  /**
   * HOOK MODE: Deterministic 4.4s choreography triggered by tapping the invisible 44x44dp
   * target at top-right below the status bar on any screen.
   */
  fun triggerHookMode() {
    cancelJobs()
    val ferry =
      _uiState.value.places.firstOrNull { it.id == DemoScript.FERRY_BUILDING_ID }
        ?: _uiState.value.places.first()
    val route = Routes.tripDoloresToFerryBuilding

    // 0.00s: Close everything; open Choose a ride for Ferry Building with UberX selected
    _uiState.update {
      it.copy(
        activeTab = MainTab.Home,
        activeModal = ActiveSheetModal.None,
        selectedDestination = ferry,
        activeRoutePoints = route,
        ridePhase = RidePhase.ChooseRide,
        selectedProductId = DemoScript.UBERX_ID,
        carPopGeneration = it.carPopGeneration + 1,
        hookScrollToIndex = 0,
        hookScrollTrigger = it.hookScrollTrigger + 1,
        approachProgress = 0f,
        driverArrived = false,
        arrivingMinutesLeft = 3,
        isHookModeRunning = true,
      )
    }

    hookJob = viewModelScope.launch {
      // 0.35s: tap Comfort
      delay(DemoScript.T_SELECT_COMFORT_MS)
      selectProduct(DemoScript.COMFORT_ID)

      // 0.65s: tap UberXL
      delay(DemoScript.T_SELECT_UBERXL_MS - DemoScript.T_SELECT_COMFORT_MS)
      selectProduct(DemoScript.UBERXL_ID)

      // 0.90s: scroll list up 3 rows (smooth ease-out over 0.35s)
      delay(DemoScript.T_SCROLL_START_MS - DemoScript.T_SELECT_UBERXL_MS)
      _uiState.update {
        it.copy(
          hookScrollToIndex = 3,
          hookScrollTrigger = it.hookScrollTrigger + 1,
        )
      }

      // 1.40s: tap Black (cars pop to black by 1.70s)
      delay(DemoScript.T_SELECT_BLACK_MS - DemoScript.T_SCROLL_START_MS)
      selectProduct(DemoScript.BLACK_ID)

      // 1.80s: tap Choose Black -> Finding your ride (skips Confirm pickup)
      delay(DemoScript.T_CHOOSE_BLACK_MS - DemoScript.T_SELECT_BLACK_MS)
      _uiState.update {
        it.copy(
          ridePhase = RidePhase.FindingRide,
          approachProgress = 0f,
          driverArrived = false,
        )
      }

      // 2.40s: matched -> cross-fade to approach map with Daniel · Lincoln Aviator · Black · 7BLK904 · 4.98
      delay(DemoScript.T_MATCHED_MS - DemoScript.T_CHOOSE_BLACK_MS)
      _uiState.update {
        it.copy(
          ridePhase = RidePhase.DriverArriving,
          approachProgress = 0f,
          driverArrived = false,
          arrivingMinutesLeft = 1,
        )
      }

      // 2.50s - 4.30s: car drives the approach route
      delay(DemoScript.T_APPROACH_START_MS - DemoScript.T_MATCHED_MS)
      val driveDuration = (DemoScript.T_APPROACH_END_MS - DemoScript.T_APPROACH_START_MS).toFloat()
      val driveStart = System.currentTimeMillis()
      while (true) {
        val elapsed = System.currentTimeMillis() - driveStart
        val p = (elapsed / driveDuration).coerceIn(0f, 1f)
        _uiState.update { it.copy(approachProgress = p) }
        if (p >= 1f) break
        delay(16L)
      }

      // 4.40s: "Your Uber is here"
      delay((DemoScript.T_ARRIVED_MS - DemoScript.T_APPROACH_END_MS).coerceAtLeast(0L))
      _uiState.update {
        it.copy(
          approachProgress = 1f,
          driverArrived = true,
          arrivingMinutesLeft = 0,
          isHookModeRunning = false,
        )
      }
    }
  }

  private fun cancelJobs() {
    flowJob?.cancel()
    flowJob = null
    hookJob?.cancel()
    hookJob = null
  }
}
