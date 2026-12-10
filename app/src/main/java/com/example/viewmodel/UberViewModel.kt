package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDataSource
import com.example.data.DemoScript
import com.example.data.DriverPreferences
import com.example.data.FixtureDataSource
import com.example.data.Fixtures
import com.example.data.LocationService
import com.example.data.Routes
import com.example.firebase.FirestoreDriver
import com.example.firebase.FirestoreRide
import com.example.firebase.UberFirestoreRepository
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
import com.example.theme.Brand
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
  val apiSearchResults: List<Place> = emptyList(),
  val isSearchingPublicApi: Boolean = false,
  val userCurrentLocationName: String = "Localização atual (Toque para GPS)",
  val userCurrentCoordinate: LatLng = Routes.doloresPickup,
  val hasRealGpsLocation: Boolean = false,
  val searchQuery: String = "",
  val stops: List<String> = emptyList(),
  val pickupTimeLabel: String = Brand.Copy.NOW,
  val riderTargetLabel: String = Brand.Copy.FOR_ME,
  val paymentMethodLabel: String = Brand.DEFAULT_PAYMENT,
  val selectedDestination: Place? = null,
  val activeRoutePoints: List<LatLng> = Routes.tripDoloresToFerryBuilding,
  val products: List<RideProduct> = emptyList(),
  val selectedProductId: String = "ubertinho_kwid",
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
  val userRole: UserRole = UserRole.Client,
  val appModeChosen: Boolean = true,
  val currentUserId: String? = null,
  val currentUserName: String = "",
  val myDriverProfile: FirestoreDriver? = null,
  val linkedDriver: FirestoreDriver? = null,
  val availableDrivers: List<FirestoreDriver> = emptyList(),
  val driverJoinError: String? = null,
  val isLinkingDriver: Boolean = false,
  val pendingDeepLinkCode: String = "",
  val liveDriverRides: List<FirestoreRide> = emptyList(),
  val livePassengerRides: List<FirestoreRide> = emptyList(),
  val activeRideId: String? = null,
  val activeRideStatus: String? = null,
  val rideStatusNotice: String? = null,
  val isSavingDriverProfile: Boolean = false,
  val firebaseSyncError: String? = null,
  val drivers: List<DriverInfo> = emptyList(),
  val driverWhatsAppNumber: String = "",
) {
  val selectedProduct: RideProduct
    get() = products.firstOrNull { it.id == selectedProductId } ?: products.first()

  val activeDriverInviteCode: String
    get() = myDriverProfile?.inviteCode ?: linkedDriver?.inviteCode ?: ""

  val filteredPlaces: List<Place>
    get() {
      val q = searchQuery.trim()
      if (q.isEmpty()) return places
      val localMatched = places.filter {
        it.name.contains(q, ignoreCase = true) || it.address.contains(q, ignoreCase = true)
      }
      val seenIds = HashSet<String>()
      return (apiSearchResults + localMatched).filter { seenIds.add(it.id) }
    }

  val recentPlaces: List<Place>
    get() = places.filter { it.isRecent }
}

class UberViewModel @JvmOverloads constructor(
  application: Application,
  private val dataSource: AppDataSource = FixtureDataSource(),
  private val repository: UberFirestoreRepository? = null,
  private val userId: String? = null,
  private val initialUserName: String = "",
  private val initialDeepLinkCode: String = "",
) : AndroidViewModel(application) {

  private val savedMode = DriverPreferences.getAppMode(application)
  private val savedDriver = DriverPreferences.getDriverInfo(application, userId ?: "local_driver")
  private val savedPhone = DriverPreferences.getDriverPhone(application)
  private val savedLinkedDriverId = DriverPreferences.getLinkedDriverId(application)

  private val _uiState =
    MutableStateFlow(
      UberUiState(
        rider = dataSource.getRider().copy(
          id = userId ?: "rider_client",
          name = initialUserName.ifBlank { "Passageiro" },
        ),
        places = dataSource.getPlaces(),
        products = dataSource.getProducts().map { prod ->
          prod.copy(driver = savedDriver, blurb = "${savedDriver.vehicleModel} · Sem taxas")
        },
        pastTrips = dataSource.getPastTrips(),
        services = dataSource.getServices(),
        contacts = dataSource.getContacts(),
        userRole = if (savedMode == "driver") UserRole.DriverAdmin else UserRole.Client,
        appModeChosen = if (repository != null) savedMode != null else true,
        currentUserId = userId,
        currentUserName = initialUserName,
        pendingDeepLinkCode = initialDeepLinkCode,
        drivers = if (DriverPreferences.hasConfiguredDriver(application)) listOf(savedDriver) else emptyList(),
        driverWhatsAppNumber = savedPhone,
      ),
    )
  val uiState: StateFlow<UberUiState> = _uiState.asStateFlow()

  private var flowJob: Job? = null
  private var hookJob: Job? = null
  private var searchJob: Job? = null
  private var userProfileJob: Job? = null
  private var myDriverJob: Job? = null
  private var linkedDriverJob: Job? = null
  private var driverRidesJob: Job? = null
  private var passengerRidesJob: Job? = null

  init {
    if (repository != null && userId != null) {
      startFirebaseSync(userId)
    }
  }

  private fun startFirebaseSync(uid: String) {
    val repo = repository ?: return

    userProfileJob?.cancel()
    userProfileJob = viewModelScope.launch {
      repo.observeUserProfile(uid).collect { profile ->
        if (profile != null) {
          val resolvedName = profile.displayName.ifBlank { initialUserName.ifBlank { "Usuário" } }
          _uiState.update { state ->
            state.copy(
              rider = state.rider.copy(id = uid, name = resolvedName, phone = profile.phone),
            )
          }
          if (profile.role == "driver") {
            DriverPreferences.saveAppMode(getApplication(), "driver")
            _uiState.update { it.copy(userRole = UserRole.DriverAdmin, appModeChosen = true) }
          } else if (profile.role == "passenger" && profile.linkedDriverId.isNotBlank()) {
            DriverPreferences.saveAppMode(getApplication(), "passenger")
            DriverPreferences.saveLinkedDriver(getApplication(), profile.linkedDriverId, null)
            _uiState.update { it.copy(userRole = UserRole.Client, appModeChosen = true) }
            observeLinkedDriver(profile.linkedDriverId)
          }
        }
      }
    }

    myDriverJob?.cancel()
    myDriverJob = viewModelScope.launch {
      repo.observeDriver(uid).collect { drv ->
        if (drv != null) {
          DriverPreferences.saveDriver(
            getApplication(),
            name = drv.name,
            phone = drv.phone,
            vehicle = drv.vehicleModel,
            plate = drv.plate,
            color = drv.vehicleColor,
          )
          _uiState.update { state ->
            val info = drv.toDriverInfo()
            val shouldApplyToProducts = state.userRole == UserRole.DriverAdmin || state.linkedDriver == null
            state.copy(
              myDriverProfile = drv,
              driverWhatsAppNumber = if (shouldApplyToProducts) drv.phone else state.driverWhatsAppNumber,
              drivers = if (shouldApplyToProducts) listOf(info) else state.drivers,
              products = if (shouldApplyToProducts) {
                state.products.map { it.copy(driver = info, blurb = "${info.vehicleModel} · Sem taxas") }
              } else state.products,
            )
          }
        }
      }
    }

    driverRidesJob?.cancel()
    driverRidesJob = viewModelScope.launch {
      repo.observeRidesForDriver(uid).collect { rides ->
        _uiState.update { state ->
          val driverPast = if (state.userRole == UserRole.DriverAdmin) {
            rides.filter { it.status == "completed" }.map { it.toPastTrip() }
          } else {
            state.pastTrips
          }
          state.copy(
            liveDriverRides = rides,
            pastTrips = if (state.userRole == UserRole.DriverAdmin) driverPast else state.pastTrips,
          )
        }
      }
    }

    passengerRidesJob?.cancel()
    passengerRidesJob = viewModelScope.launch {
      repo.observeRidesForPassenger(uid).collect { rides ->
        _uiState.update { state ->
          val passengerPast = if (state.userRole == UserRole.Client) {
            rides.filter { it.status == "completed" }.map { it.toPastTrip() }
          } else {
            state.pastTrips
          }
          state.copy(
            livePassengerRides = rides,
            pastTrips = if (state.userRole == UserRole.Client) passengerPast else state.pastTrips,
          )
        }

        val trackedId = _uiState.value.activeRideId
        val activeRide = if (trackedId != null) {
          rides.firstOrNull { it.id == trackedId }
        } else {
          rides.firstOrNull { it.status in listOf("pending", "accepted", "arriving", "in_progress") }
        }
        if (activeRide != null) {
          reconcilePassengerRideState(activeRide)
        }
      }
    }

    if (!savedLinkedDriverId.isNullOrBlank()) {
      observeLinkedDriver(savedLinkedDriverId)
    }

    refreshAvailableDrivers()

    val deepLink = initialDeepLinkCode.trim().uppercase()
    if (deepLink.isNotEmpty()) {
      linkPassengerToDriverByCode(deepLink)
    }
  }

  private fun observeLinkedDriver(driverId: String) {
    val repo = repository ?: return
    linkedDriverJob?.cancel()
    linkedDriverJob = viewModelScope.launch {
      repo.observeDriver(driverId).collect { drv ->
        if (drv != null) {
          DriverPreferences.saveLinkedDriver(getApplication(), drv.driverId, drv.inviteCode)
          val info = drv.toDriverInfo()
          _uiState.update { state ->
            state.copy(
              linkedDriver = drv,
              driverWhatsAppNumber = drv.phone,
              drivers = listOf(info),
              products = state.products.map { it.copy(driver = info, blurb = "${info.vehicleModel} · Sem taxas") },
            )
          }
        }
      }
    }
  }

  private fun reconcilePassengerRideState(ride: FirestoreRide) {
    val cur = _uiState.value
    val prevStatus = cur.activeRideStatus
    if (prevStatus == ride.status && cur.activeRideId == ride.id) return

    when (ride.status) {
      "pending" -> {
        _uiState.update {
          it.copy(
            activeRideId = ride.id,
            activeRideStatus = ride.status,
            ridePhase = if (it.ridePhase == RidePhase.None) RidePhase.FindingRide else it.ridePhase,
          )
        }
      }
      "accepted" -> {
        _uiState.update {
          it.copy(
            activeRideId = ride.id,
            activeRideStatus = ride.status,
            rideStatusNotice = null,
          )
        }
        startDriverArriving(durationMs = 8000L, arriveAtEnd = false)
      }
      "arriving" -> {
        flowJob?.cancel()
        _uiState.update {
          it.copy(
            activeRideId = ride.id,
            activeRideStatus = ride.status,
            ridePhase = RidePhase.DriverArriving,
            approachProgress = 1f,
            driverArrived = true,
            arrivingMinutesLeft = 0,
          )
        }
      }
      "in_progress" -> {
        _uiState.update {
          it.copy(
            activeRideId = ride.id,
            activeRideStatus = ride.status,
          )
        }
        startOnTrip(autoCompleteLocally = false)
      }
      "completed" -> {
        if (cur.activeRideId == ride.id && cur.ridePhase != RidePhase.None && cur.ridePhase != RidePhase.RateTrip) {
          _uiState.update {
            it.copy(
              activeRideId = ride.id,
              activeRideStatus = ride.status,
            )
          }
          completeTripToRate(syncToFirestore = false)
        }
      }
      "cancelled" -> {
        if (cur.activeRideId == ride.id) {
          cancelJobs()
          _uiState.update {
            it.copy(
              activeRideId = null,
              activeRideStatus = null,
              ridePhase = RidePhase.None,
              rideStatusNotice = "Corrida cancelada.",
            )
          }
        }
      }
    }
  }

  fun handleDeepLinkCode(codeOrId: String) {
    val cleaned = codeOrId.trim().uppercase()
    if (cleaned.isEmpty()) return
    _uiState.update { it.copy(pendingDeepLinkCode = cleaned) }
    linkPassengerToDriverByCode(cleaned)
  }

  fun refreshAvailableDrivers() {
    val repo = repository ?: return
    viewModelScope.launch {
      repo.listActiveDrivers().onSuccess { list ->
        _uiState.update { it.copy(availableDrivers = list) }
      }
    }
  }

  fun chooseDriverMode() {
    DriverPreferences.saveAppMode(getApplication(), "driver")
    _uiState.update {
      it.copy(
        userRole = UserRole.DriverAdmin,
        appModeChosen = true,
        driverJoinError = null,
        activeModal = ActiveSheetModal.None,
      )
    }
    val uid = userId
    if (repository != null && uid != null) {
      viewModelScope.launch {
        repository.saveUserProfile(
          uid = uid,
          displayName = _uiState.value.currentUserName.ifBlank { DriverPreferences.getDriverName(getApplication()) },
          phone = _uiState.value.driverWhatsAppNumber,
          role = "driver",
        )
      }
    }
  }

  fun linkPassengerToDriverByCode(inviteCode: String) {
    val normalized = inviteCode.trim().uppercase()
    if (normalized.length < 4) {
      _uiState.update { it.copy(driverJoinError = "Digite o código do motorista (mínimo 4 caracteres).") }
      return
    }
    val repo = repository ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isLinkingDriver = true, driverJoinError = null) }
      repo.findDriverByInviteCode(normalized)
        .onSuccess { drv ->
          if (drv != null) {
            bindClientToDriver(drv)
          } else {
            // Also try direct driverId fallback if a UID link was shared
            repo.getDriverById(inviteCode.trim()).onSuccess { byId ->
              if (byId != null) {
                bindClientToDriver(byId)
              } else {
                _uiState.update {
                  it.copy(
                    isLinkingDriver = false,
                    driverJoinError = "Nenhum motorista ativo encontrado com o código \"$normalized\".",
                  )
                }
              }
            }.onFailure { err ->
              _uiState.update {
                it.copy(
                  isLinkingDriver = false,
                  driverJoinError = err.localizedMessage ?: "Erro ao buscar motorista.",
                )
              }
            }
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isLinkingDriver = false,
              driverJoinError = err.localizedMessage ?: "Erro de conexão com o Firebase.",
            )
          }
        }
    }
  }

  fun bindClientToDriver(drv: FirestoreDriver) {
    DriverPreferences.saveAppMode(getApplication(), "passenger")
    DriverPreferences.saveLinkedDriver(getApplication(), drv.driverId, drv.inviteCode)
    val info = drv.toDriverInfo()
    _uiState.update { state ->
      state.copy(
        userRole = UserRole.Client,
        appModeChosen = true,
        linkedDriver = drv,
        isLinkingDriver = false,
        driverJoinError = null,
        driverWhatsAppNumber = drv.phone,
        drivers = listOf(info),
        products = state.products.map { it.copy(driver = info, blurb = "${info.vehicleModel} · Sem taxas") },
        activeModal = ActiveSheetModal.None,
      )
    }
    observeLinkedDriver(drv.driverId)
    val uid = userId
    if (repository != null && uid != null) {
      viewModelScope.launch {
        repository.saveUserProfile(
          uid = uid,
          displayName = _uiState.value.currentUserName.ifBlank { _uiState.value.rider.name },
          phone = _uiState.value.rider.phone,
          role = "passenger",
          linkedDriverId = drv.driverId,
        )
      }
    }
  }

  fun openRoleSelection() {
    refreshAvailableDrivers()
    _uiState.update { it.copy(appModeChosen = false, activeModal = ActiveSheetModal.None, ridePhase = RidePhase.None) }
  }

  fun fetchDeviceLocation(context: Context) {
    viewModelScope.launch {
      _uiState.update { it.copy(userCurrentLocationName = "Obtendo GPS...") }
      val gpsCoord = LocationService.getCurrentLocation(context)
      if (gpsCoord != null) {
        val addressName = LocationService.reverseGeocode(gpsCoord.lat, gpsCoord.lon)
        _uiState.update { state ->
          state.copy(
            userCurrentCoordinate = gpsCoord,
            userCurrentLocationName = addressName.ifBlank { "Sua localização atual (GPS)" },
            hasRealGpsLocation = true,
          )
        }
      } else {
        _uiState.update { state ->
          state.copy(
            userCurrentLocationName = "Matinhos - PR (Ative o GPS para precisão)",
            hasRealGpsLocation = false,
          )
        }
      }
    }
  }

  fun selectTab(tab: MainTab) {
    _uiState.update { it.copy(activeTab = tab) }
  }

  fun setUserRole(role: UserRole) {
    val modeStr = if (role == UserRole.DriverAdmin) "driver" else "passenger"
    DriverPreferences.saveAppMode(getApplication(), modeStr)
    _uiState.update { it.copy(userRole = role, appModeChosen = true, activeModal = ActiveSheetModal.None) }
  }

  fun updateRiderProfile(name: String, email: String, phone: String) {
    _uiState.update { state ->
      state.copy(
        rider = state.rider.copy(name = name, email = email, phone = phone),
      )
    }
    val uid = userId
    if (repository != null && uid != null) {
      viewModelScope.launch {
        repository.saveUserProfile(
          uid = uid,
          displayName = name,
          phone = phone,
          role = if (_uiState.value.userRole == UserRole.DriverAdmin) "driver" else "passenger",
          linkedDriverId = _uiState.value.linkedDriver?.driverId.orEmpty(),
        )
      }
    }
  }

  fun updateDriverProfile(name: String, phone: String, vehicle: String, plate: String, color: String = "Branco") {
    val cleanPhone = phone.filter { it.isDigit() }
    val cleanName = name.trim().ifBlank { "Motorista" }
    val cleanVehicle = vehicle.trim().ifBlank { "Carro" }
    val cleanPlate = plate.trim().uppercase().ifBlank { "---" }
    val cleanColor = color.trim().ifBlank { "Branco" }

    DriverPreferences.saveDriver(getApplication(), cleanName, cleanPhone, cleanVehicle, cleanPlate, cleanColor)
    val updatedDriver = DriverPreferences.getDriverInfo(getApplication(), userId ?: "local_driver")
    _uiState.update { state ->
      val updatedProducts = state.products.map { prod ->
        prod.copy(
          driver = updatedDriver,
          blurb = "${updatedDriver.vehicleModel} · Sem taxas",
        )
      }
      state.copy(
        driverWhatsAppNumber = cleanPhone,
        drivers = listOf(updatedDriver),
        products = updatedProducts,
        firebaseSyncError = null,
      )
    }

    val uid = userId
    if (repository != null && uid != null) {
      viewModelScope.launch {
        _uiState.update { it.copy(isSavingDriverProfile = true, firebaseSyncError = null) }
        repository.saveDriverProfile(
          driverId = uid,
          name = cleanName,
          phone = cleanPhone,
          vehicleModel = cleanVehicle,
          vehicleColor = cleanColor,
          plate = cleanPlate,
        ).onSuccess { drv ->
          _uiState.update { it.copy(myDriverProfile = drv, isSavingDriverProfile = false) }
        }.onFailure { err ->
          _uiState.update {
            it.copy(
              isSavingDriverProfile = false,
              firebaseSyncError = "Erro ao salvar no Firebase: ${err.localizedMessage}",
            )
          }
        }
        repository.saveUserProfile(
          uid = uid,
          displayName = cleanName,
          phone = cleanPhone,
          role = "driver",
        )
      }
    }
  }

  fun advanceRideAsDriver(ride: FirestoreRide, newStatus: String) {
    val repo = repository ?: return
    viewModelScope.launch {
      repo.updateRideStatus(ride.id, newStatus).onFailure { err ->
        _uiState.update { it.copy(firebaseSyncError = err.localizedMessage) }
      }
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
    searchJob?.cancel()
    val q = query.trim()
    if (q.length < 2) {
      _uiState.update { it.copy(apiSearchResults = emptyList(), isSearchingPublicApi = false) }
      return
    }
    searchJob = viewModelScope.launch {
      _uiState.update { it.copy(isSearchingPublicApi = true) }
      delay(350L)
      val results = LocationService.searchAddresses(q)
      _uiState.update { it.copy(apiSearchResults = results, isSearchingPublicApi = false) }
    }
  }

  fun openWhereTo(initialQuery: String = "") {
    cancelJobs()
    _uiState.update {
      it.copy(
        ridePhase = RidePhase.WhereTo,
        searchQuery = initialQuery,
        apiSearchResults = emptyList(),
        isSearchingPublicApi = false,
        activeModal = ActiveSheetModal.None,
        rideStatusNotice = null,
      )
    }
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
    val origin = _uiState.value.userCurrentCoordinate
    val route = Routes.routeForDestination(place.id, place.coordinate, origin)
    val estimatedBrl = Routes.estimateFareBrl(origin, place.coordinate)
    _uiState.update { state ->
      state.copy(
        selectedDestination = place,
        activeRoutePoints = route,
        products = state.products.map { it.copy(priceUsd = estimatedBrl) },
        ridePhase = RidePhase.ChooseRide,
        selectedProductId = state.products.firstOrNull()?.id ?: "ubertinho_kwid",
        carPopGeneration = state.carPopGeneration + 1,
        hookScrollToIndex = null,
        activeModal = ActiveSheetModal.None,
        isHookModeRunning = false,
        rideStatusNotice = null,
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
    val state = _uiState.value
    if (state.ridePhase == RidePhase.FindingRide && state.activeRideId != null && repository != null) {
      val rideId = state.activeRideId
      viewModelScope.launch {
        repository.updateRideStatus(rideId, "cancelled")
      }
    }
    _uiState.update { cur ->
      when (cur.ridePhase) {
        RidePhase.WhereTo -> cur.copy(ridePhase = RidePhase.None)
        RidePhase.ChooseRide -> cur.copy(ridePhase = RidePhase.WhereTo)
        RidePhase.ConfirmPickup -> cur.copy(ridePhase = RidePhase.ChooseRide)
        RidePhase.FindingRide -> cur.copy(ridePhase = RidePhase.ChooseRide, activeRideId = null, activeRideStatus = null)
        RidePhase.DriverArriving -> cur.copy(ridePhase = RidePhase.None)
        RidePhase.OnTrip -> cur.copy(ridePhase = RidePhase.None)
        RidePhase.RateTrip -> cur.copy(ridePhase = RidePhase.None)
        RidePhase.None -> cur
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
    val state = _uiState.value
    _uiState.update {
      it.copy(
        ridePhase = RidePhase.FindingRide,
        approachProgress = 0f,
        driverArrived = false,
        tripProgress = 0f,
        firebaseSyncError = null,
      )
    }

    val repo = repository
    val uid = userId
    val targetDriver = state.linkedDriver ?: state.myDriverProfile ?: state.availableDrivers.firstOrNull()

    if (repo != null && uid != null && targetDriver != null) {
      val dest = state.selectedDestination
      val ride = FirestoreRide(
        passengerId = uid,
        passengerName = state.rider.name.ifBlank { "Passageiro" },
        passengerPhone = state.rider.phone,
        driverId = targetDriver.driverId,
        driverName = targetDriver.name,
        vehicleLabel = "${targetDriver.vehicleModel} · ${targetDriver.plate}",
        originName = state.userCurrentLocationName.ifBlank { "Matinhos - PR" },
        originLat = state.userCurrentCoordinate.lat,
        originLon = state.userCurrentCoordinate.lon,
        destinationName = dest?.name ?: "Matinhos",
        destinationAddress = dest?.address ?: "Matinhos - PR",
        destLat = dest?.coordinate?.lat ?: Routes.doloresPickup.lat,
        destLon = dest?.coordinate?.lon ?: Routes.doloresPickup.lon,
        priceBrl = state.selectedProduct.priceUsd,
        paymentMethod = state.paymentMethodLabel,
      )
      flowJob = viewModelScope.launch {
        repo.createRideRequest(ride)
          .onSuccess { rideId ->
            _uiState.update { it.copy(activeRideId = rideId, activeRideStatus = "pending") }
          }
          .onFailure { err ->
            _uiState.update {
              it.copy(firebaseSyncError = "Não foi possível enviar pedido ao Firebase: ${err.localizedMessage}")
            }
          }
      }
    } else if (repo == null) {
      // Offline / Robolectric test mode fallback
      flowJob = viewModelScope.launch {
        delay(DemoScript.NORMAL_FINDING_DURATION_MS)
        startDriverArriving(durationMs = DemoScript.NORMAL_APPROACH_DURATION_MS, arriveAtEnd = true)
      }
    } else {
      _uiState.update {
        it.copy(firebaseSyncError = "Vincule um motorista antes de chamar via servidor Firebase.")
      }
    }
  }

  private fun startDriverArriving(durationMs: Long, arriveAtEnd: Boolean = true) {
    flowJob?.cancel()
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
            p >= 1f -> if (arriveAtEnd) 0 else 1
            p >= 0.66f -> 1
            p >= 0.33f -> (startEta - 1).coerceAtLeast(1)
            else -> startEta
          }
        _uiState.update {
          it.copy(
            approachProgress = p,
            arrivingMinutesLeft = remainingMin,
            driverArrived = arriveAtEnd && p >= 1f,
          )
        }
        if (p >= 1f) break
        delay(frameMs)
      }
    }
  }

  fun startOnTrip(autoCompleteLocally: Boolean = true) {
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
      if (autoCompleteLocally) {
        delay(400L)
        completeTripToRate(syncToFirestore = true)
      }
    }
  }

  fun completeTripToRate(syncToFirestore: Boolean = true) {
    cancelJobs()
    val rideId = _uiState.value.activeRideId
    if (syncToFirestore && repository != null && rideId != null) {
      viewModelScope.launch {
        repository.updateRideStatus(rideId, "completed")
      }
    }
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
    val totalStr = "R$ " + String.format(java.util.Locale("pt", "BR"), "%.2f", prod.priceUsd + tip)
    val newPastTrip =
      if (dest != null && repository == null) {
        PastTrip(
          id = "trip_${System.currentTimeMillis()}",
          destinationId = dest.id,
          destinationName = dest.name,
          destinationAddress = dest.address.substringBefore(","),
          dateLabel = "Agora",
          priceFormatted = totalStr,
          carLabel = "${prod.driver.name} · ${prod.driver.vehicleModel}",
          routePoints = state.activeRoutePoints,
        )
      } else null

    val rideId = state.activeRideId
    if (repository != null && rideId != null && state.starRating > 0) {
      viewModelScope.launch {
        repository.submitRideRating(rideId, state.starRating, tip)
      }
    }

    cancelJobs()
    _uiState.update { cur ->
      cur.copy(
        ridePhase = RidePhase.None,
        activeTab = MainTab.Home,
        activeRideId = null,
        activeRideStatus = null,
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
        timeLabel = "Agora",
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
          category = "Recente",
          defaultTripMinutes = 15,
        )
    selectDestination(place)
  }

  fun addNewDriver(name: String, vehicleModel: String, vehicleColor: String, plate: String, rating: Double) {
    updateDriverProfile(name = name, phone = _uiState.value.driverWhatsAppNumber, vehicle = vehicleModel, plate = plate, color = vehicleColor)
    closeModal()
  }

  fun addNewRide(destinationName: String, address: String, price: Double, carLabel: String) {
    val newTrip = PastTrip(
      id = "trip_${System.currentTimeMillis()}",
      destinationId = "custom_${System.currentTimeMillis()}",
      destinationName = destinationName,
      destinationAddress = address,
      dateLabel = "Adicionada",
      priceFormatted = "R$ " + String.format(java.util.Locale("pt", "BR"), "%.2f", price),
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

  fun resetToLaunch() {
    cancelJobs()
    _uiState.update {
      it.copy(
        ridePhase = RidePhase.None,
        activeTab = MainTab.Home,
        activeModal = ActiveSheetModal.None,
        isHookModeRunning = false,
      )
    }
  }

  fun triggerHookMode() {
    // No-op or quick demo preview using active Matinhos destination
    val firstPlace = _uiState.value.places.firstOrNull() ?: return
    selectDestination(firstPlace)
  }

  private fun cancelJobs() {
    flowJob?.cancel()
    flowJob = null
    hookJob?.cancel()
    hookJob = null
  }
}

private fun FirestoreDriver.toDriverInfo(): DriverInfo = DriverInfo(
  id = driverId.ifBlank { id },
  name = name,
  rating = rating,
  vehicleModel = vehicleModel,
  vehicleColor = vehicleColor,
  plate = plate,
  isTopRated = rating >= 4.8,
  usesMarcusPhoto = false,
)

private fun FirestoreRide.toPastTrip(): PastTrip = PastTrip(
  id = id.ifBlank { "ride_${createdAt?.seconds ?: 0L}" },
  destinationId = "fs_${destinationName.hashCode()}",
  destinationName = destinationName,
  destinationAddress = originName,
  dateLabel = statusLabelPt(status),
  priceFormatted = "R$ " + String.format(java.util.Locale("pt", "BR"), "%.2f", priceBrl + tipBrl),
  carLabel = "$driverName · $vehicleLabel",
  routePoints = Routes.smoothArc(
    LatLng(originLat, originLon),
    LatLng(destLat, destLon),
  ),
)

private fun statusLabelPt(status: String): String = when (status) {
  "pending" -> "Aguardando motorista"
  "accepted" -> "Aceita"
  "arriving" -> "Motorista chegando"
  "in_progress" -> "Em andamento"
  "completed" -> "Concluída"
  "cancelled" -> "Cancelada"
  else -> status
}
