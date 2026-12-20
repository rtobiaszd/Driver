package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.components.extractCodeFromQrPayload
import com.example.data.AppDataSource
import com.example.data.AppUpdater
import com.example.data.AvailableAppUpdate
import com.example.data.CatalogImporter
import com.example.data.DemoScript
import com.example.data.DriverPreferences
import com.example.data.FixtureDataSource
import com.example.data.ImportedCatalogResult
import com.example.data.LocationService
import com.example.data.RideAlertNotifier
import com.example.data.Routes
import com.example.firebase.FirestoreAppRelease
import com.example.firebase.FirestoreAuthorizedCommerce
import com.example.firebase.FirestoreAuthorizedDriver
import com.example.firebase.FirestoreCommerce
import com.example.firebase.FirestoreCommerceItem
import com.example.firebase.FirestoreCommerceOrder
import com.example.firebase.FirestoreDriver
import com.example.firebase.FirestoreFriendship
import com.example.firebase.FirestorePixRequest
import com.example.firebase.FirestoreRide
import com.example.firebase.UberFirestoreRepository
import com.example.service.DriverOnlineService
import com.example.model.ActiveSheetModal
import com.example.model.AdminTab
import com.example.model.AppServiceSection
import com.example.model.ChatMessage
import com.example.model.CommerceCategoryFilter
import com.example.model.CommerceTab
import com.example.model.ContactPerson
import com.example.model.DispatchMode
import com.example.model.DriverInfo
import com.example.model.DriverTab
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
  val userCurrentLocationName: String = "Localização atual (Toque para obter GPS)",
  val userCurrentCoordinate: LatLng = Routes.doloresPickup,
  val userCurrentCoordsLabel: String = "",
  val userCurrentAccuracyMeters: Float? = null,
  val hasRealGpsLocation: Boolean = false,
  val isFetchingGps: Boolean = false,
  val gpsErrorNotice: String? = null,
  val isEditingPickup: Boolean = false,
  val pickupSearchQuery: String = "",
  val pickupSearchResults: List<Place> = emptyList(),
  val isSearchingPickupApi: Boolean = false,
  val searchQuery: String = "",
  val stops: List<String> = emptyList(),
  val pickupTimeLabel: String = Brand.Copy.NOW,
  val riderTargetLabel: String = Brand.Copy.FOR_ME,
  val paymentMethodLabel: String = Brand.DEFAULT_PAYMENT,
  val selectedSeats: Int = 1,
  val seatPreference: String = "Indiferente",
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
  val driverTab: DriverTab = DriverTab.MapHome,
  val isDriverOnline: Boolean = true,
  val hideDriverEarnings: Boolean = false,
  val incomingRidePopup: FirestoreRide? = null,
  val appModeChosen: Boolean = true,
  val currentUserId: String? = null,
  val currentUserName: String = "",
  val currentUserEmail: String = "",
  val isSuperAdmin: Boolean = false,
  val isAuthorizedDriver: Boolean = false,
  val authorizedDriverRecord: FirestoreAuthorizedDriver? = null,
  val authorizedDriversList: List<FirestoreAuthorizedDriver> = emptyList(),
  val isSavingAuthorizedDriver: Boolean = false,
  val adminAuthNotice: String? = null,
  val isAuthorizedCommerce: Boolean = false,
  val authorizedCommerceRecord: FirestoreAuthorizedCommerce? = null,
  val authorizedCommercesList: List<FirestoreAuthorizedCommerce> = emptyList(),
  val isSavingAuthorizedCommerce: Boolean = false,
  val adminCommerceAuthNotice: String? = null,
  val commercePixRequestNotice: String? = null,
  val adminTab: AdminTab = AdminTab.Overview,
  val adminPixRequests: List<FirestorePixRequest> = emptyList(),
  val myPixRequests: List<FirestorePixRequest> = emptyList(),
  val allDriversForAdmin: List<FirestoreDriver> = emptyList(),
  val isResolvingPixId: String? = null,
  val passengerFriendships: List<FirestoreFriendship> = emptyList(),
  val driverFriendships: List<FirestoreFriendship> = emptyList(),
  val validatedDriverForCode: FirestoreDriver? = null,
  val validatedAddedVia: String = "code",
  val friendRequestNotice: String? = null,
  val selectedFriendDriverId: String? = null,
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
  val busyFriendshipIds: Set<String> = emptySet(),
  val busyRideId: String? = null,
  val apkDownloadUrl: String = "",
  val appReleaseConfig: FirestoreAppRelease? = null,
  val availableAppUpdate: AvailableAppUpdate? = null,
  val isCheckingUpdate: Boolean = false,
  val isSavingAppRelease: Boolean = false,
  val updateStatusNotice: String? = null,
  val autoUpdateTriggeredVersion: Int = 0,
  val firebaseSyncError: String? = null,
  val drivers: List<DriverInfo> = emptyList(),
  val driverWhatsAppNumber: String = "",
  val requiresAcceptedFriendGate: Boolean = false,
  val dispatchMode: DispatchMode = DispatchMode.SingleFriend,
  val driverPixRequestNotice: String? = null,
  val selectedServiceSection: AppServiceSection = AppServiceSection.Delivery,
  val commerceTab: CommerceTab = CommerceTab.Orders,
  val selectedCommerceCategory: CommerceCategoryFilter = CommerceCategoryFilter.All,
  val commerceSearchQuery: String = "",
  val commerces: List<FirestoreCommerce> = emptyList(),
  val allCommerceItems: List<FirestoreCommerceItem> = emptyList(),
  val myCommerceProfile: FirestoreCommerce? = null,
  val liveCustomerOrders: List<FirestoreCommerceOrder> = emptyList(),
  val liveCommerceOrders: List<FirestoreCommerceOrder> = emptyList(),
  val isSavingCommerce: Boolean = false,
  val commerceNotice: String? = null,
  val isImportingCatalog: Boolean = false,
  val catalogImportResult: ImportedCatalogResult? = null,
  val catalogImportError: String? = null,
  val isUserProfileLoaded: Boolean = false,
  val requiresMandatoryClientPhone: Boolean = false,
  val clientPhoneNotice: String? = null,
) {
  val hasValidClientPhone: Boolean
    get() = rider.phone.filter { it.isDigit() }.length >= 10

  val pendingAdminPixRequests: List<FirestorePixRequest>
    get() = adminPixRequests.filter { it.status == "pending" }

  val myPendingDriverPix: Boolean
    get() = myPixRequests.any { it.requestType == "driver" && it.status == "pending" }

  val myPendingCommercePix: Boolean
    get() = myPixRequests.any { it.requestType == "commerce" && it.status == "pending" }
  val selectedProduct: RideProduct
    get() = products.firstOrNull { it.id == selectedProductId } ?: products.first()

  val seatOptionLabel: String
    get() {
      val base = if (selectedSeats == 1) "1 lugar" else "$selectedSeats lugares"
      return if (seatPreference == "Indiferente") base else "$base · $seatPreference"
    }

  val activeDriverInviteCode: String
    get() = myDriverProfile?.inviteCode ?: linkedDriver?.inviteCode ?: ""

  val acceptedDriverFriends: List<FirestoreFriendship>
    get() = passengerFriendships.filter { it.status == "accepted" }

  val pendingDriverFriends: List<FirestoreFriendship>
    get() = passengerFriendships.filter { it.status == "pending" }

  val hasAcceptedFriend: Boolean
    get() = acceptedDriverFriends.isNotEmpty()

  val incomingFriendRequestsForDriver: List<FirestoreFriendship>
    get() = driverFriendships.filter { it.status == "pending" }

  val acceptedClientsForDriver: List<FirestoreFriendship>
    get() = driverFriendships.filter { it.status == "accepted" }

  val filteredPlaces: List<Place>
    get() {
      val q = searchQuery.trim()
      if (q.isEmpty()) {
        val typedOrRecent = places.filter { it.isRecent }
        return if (typedOrRecent.isNotEmpty()) typedOrRecent else places
      }
      val localMatched = places.filter {
        it.name.contains(q, ignoreCase = true) || it.address.contains(q, ignoreCase = true)
      }
      val seenIds = HashSet<String>()
      return (apiSearchResults + localMatched).filter { seenIds.add(it.id) }
    }

  val recentPlaces: List<Place>
    get() = places.filter { it.isRecent }

  val myCommerceItems: List<FirestoreCommerceItem>
    get() {
      val myId = myCommerceProfile?.commerceId?.ifBlank { myCommerceProfile.id } ?: currentUserId
      if (myId.isNullOrBlank()) return emptyList()
      return allCommerceItems.filter { it.commerceId == myId }
    }

  val filteredCommerces: List<FirestoreCommerce>
    get() {
      val q = commerceSearchQuery.trim()
      return commerces.filter { store ->
        val matchesCategory =
          selectedCommerceCategory == CommerceCategoryFilter.All ||
            store.category == selectedCommerceCategory.key
        val matchesQuery =
          q.isEmpty() ||
            store.name.contains(q, ignoreCase = true) ||
            store.neighborhood.contains(q, ignoreCase = true) ||
            store.description.contains(q, ignoreCase = true)
        matchesCategory && matchesQuery
      }
    }

  fun itemsForCommerce(commerceId: String): List<FirestoreCommerceItem> {
    return allCommerceItems.filter { it.commerceId == commerceId && it.isAvailable }
  }
}

class UberViewModel @JvmOverloads constructor(
  application: Application,
  private val dataSource: AppDataSource = FixtureDataSource(),
  private val repository: UberFirestoreRepository? = null,
  private val userId: String? = null,
  private val initialUserName: String = "",
  private val initialDeepLinkCode: String = "",
  private val initialPreLoginRole: String? = null,
  private val userEmail: String = "",
) : AndroidViewModel(application) {

  private val normalizedEmail = userEmail.trim().lowercase()
  private val isAdminUser = normalizedEmail == UberFirestoreRepository.SUPER_ADMIN_EMAIL
  private val savedMode = DriverPreferences.getAppMode(application)
  private val savedDriver = DriverPreferences.getDriverInfo(application, userId ?: "local_driver")
  private val savedPhone = DriverPreferences.getDriverPhone(application)
  private val savedLinkedDriverId = DriverPreferences.getLinkedDriverId(application)

  private val isPlanActive = isAdminUser || DriverPreferences.isDriverPlanActive(application)
  private val isCommercePlanActive = isAdminUser || DriverPreferences.isCommercePlanActive(application)

  private val initialDriverAuthorized =
    if (repository != null) isPlanActive else (isPlanActive || initialPreLoginRole == "driver")

  private val initialCommerceAuthorized =
    if (repository != null) isCommercePlanActive else (isCommercePlanActive || initialPreLoginRole == "commerce")

  private val initialRole =
    when {
      isAdminUser && savedMode == "passenger" -> UserRole.Client
      isAdminUser && (savedMode == "driver" || (repository == null && initialPreLoginRole == "driver")) -> UserRole.DriverAdmin
      isAdminUser && (savedMode == "commerce" || (repository == null && initialPreLoginRole == "commerce")) -> UserRole.CommerceAdmin
      isAdminUser -> UserRole.SuperAdmin
      (repository == null && initialPreLoginRole == "driver") || (isPlanActive && savedMode == "driver") -> UserRole.DriverAdmin
      (repository == null && initialPreLoginRole == "commerce") || (isCommercePlanActive && savedMode == "commerce") -> UserRole.CommerceAdmin
      else -> UserRole.Client
    }

  private val savedClientPhone = DriverPreferences.getClientPhone(application).filter { it.isDigit() }
  private val initialRiderPhone = savedClientPhone.ifBlank {
    if (repository == null) dataSource.getRider().phone.filter { it.isDigit() } else ""
  }

  private val _uiState =
    MutableStateFlow(
      UberUiState(
        rider = dataSource.getRider().copy(
          id = userId ?: "rider_client",
          name = initialUserName.ifBlank { "Cliente" },
          phone = initialRiderPhone,
          email = normalizedEmail,
        ),
        places = dataSource.getPlaces(),
        products = dataSource.getProducts().map { prod ->
          prod.copy(driver = savedDriver, blurb = "${savedDriver.vehicleModel} · Sem taxas")
        },
        pastTrips = dataSource.getPastTrips(),
        services = dataSource.getServices(),
        contacts = dataSource.getContacts(),
        userRole = initialRole,
        appModeChosen = true,
        currentUserId = userId,
        currentUserName = initialUserName,
        currentUserEmail = normalizedEmail,
        isSuperAdmin = isAdminUser,
        isAuthorizedDriver = initialDriverAuthorized,
        isAuthorizedCommerce = initialCommerceAuthorized,
        pendingDeepLinkCode = initialDeepLinkCode,
        drivers = if (repository == null && DriverPreferences.hasConfiguredDriver(application)) listOf(savedDriver) else emptyList(),
        driverWhatsAppNumber = savedPhone,
        apkDownloadUrl = DriverPreferences.getApkDownloadUrl(application),
        hideDriverEarnings = DriverPreferences.isDriverEarningsHidden(application),
        requiresAcceptedFriendGate = (repository != null),
        isUserProfileLoaded = (repository == null),
        requiresMandatoryClientPhone = (repository != null),
      ),
    )
  val uiState: StateFlow<UberUiState> = _uiState.asStateFlow()

  private var flowJob: Job? = null
  private var hookJob: Job? = null
  private var searchJob: Job? = null
  private var pickupSearchJob: Job? = null
  private var gpsFetchJob: Job? = null
  private var userProfileJob: Job? = null
  private var authDriverJob: Job? = null
  private var adminDriversListJob: Job? = null
  private var authCommerceJob: Job? = null
  private var adminCommercesListJob: Job? = null
  private var myDriverJob: Job? = null
  private var linkedDriverJob: Job? = null
  private var passengerFriendshipsJob: Job? = null
  private var driverFriendshipsJob: Job? = null
  private var driverRidesJob: Job? = null
  private var passengerRidesJob: Job? = null
  private var appReleaseJob: Job? = null
  private var commercesJob: Job? = null
  private var commerceItemsJob: Job? = null
  private var customerOrdersJob: Job? = null
  private var commerceOrdersJob: Job? = null
  private var myPixRequestsJob: Job? = null
  private var adminPixRequestsJob: Job? = null
  private var adminAllDriversJob: Job? = null
  private var observedOrdersCommerceId: String? = null
  private var hasExplicitRoleSelection: Boolean = false

  private var isAppInForeground: Boolean = true
  private val alertedPendingRideIds = mutableSetOf<String>()

  init {
    if (repository != null && userId != null) {
      startFirebaseSync(userId)
    }
  }

  private fun startFirebaseSync(uid: String) {
    val repo = repository ?: return

    authDriverJob?.cancel()
    authDriverJob = viewModelScope.launch {
      repo.observeAuthorizedDriverByEmail(normalizedEmail).collect { authRec ->
        val authorized = isAdminUser || (authRec?.isActive == true)
        val liveSavedMode = DriverPreferences.getAppMode(getApplication())
        _uiState.update { state ->
          val nextRole = if (!authorized && state.userRole == UserRole.DriverAdmin) UserRole.Client else state.userRole
          val nextPhone =
            if (state.driverWhatsAppNumber.isBlank() && !authRec?.phone.isNullOrBlank()) authRec!!.phone
            else state.driverWhatsAppNumber
          state.copy(
            authorizedDriverRecord = authRec,
            isAuthorizedDriver = authorized,
            userRole = nextRole,
            driverWhatsAppNumber = nextPhone,
          )
        }
        if (!authorized && liveSavedMode == "driver") {
          DriverPreferences.saveAppMode(getApplication(), "passenger")
        } else if (!hasExplicitRoleSelection && liveSavedMode == "driver" && authorized && _uiState.value.userRole == UserRole.Client) {
          _uiState.update { it.copy(userRole = UserRole.DriverAdmin) }
        }
        syncDriverOnlineService()
      }
    }

    authCommerceJob?.cancel()
    authCommerceJob = viewModelScope.launch {
      repo.observeAuthorizedCommerceByEmail(normalizedEmail).collect { authCom ->
        val authorizedCom = isAdminUser || (authCom?.isActive == true)
        val liveSavedMode = DriverPreferences.getAppMode(getApplication())
        _uiState.update { state ->
          val nextRole = if (!authorizedCom && state.userRole == UserRole.CommerceAdmin) UserRole.Client else state.userRole
          val nextRiderPhone =
            if (state.rider.phone.isBlank() && !authCom?.phone.isNullOrBlank()) authCom!!.phone
            else state.rider.phone
          state.copy(
            authorizedCommerceRecord = authCom,
            isAuthorizedCommerce = authorizedCom,
            userRole = nextRole,
            rider = state.rider.copy(phone = nextRiderPhone),
          )
        }
        if (!authorizedCom && liveSavedMode == "commerce") {
          DriverPreferences.saveAppMode(getApplication(), "passenger")
        } else if (!hasExplicitRoleSelection && authorizedCom && liveSavedMode == "commerce" && _uiState.value.userRole == UserRole.Client) {
          _uiState.update { it.copy(userRole = UserRole.CommerceAdmin) }
        }
      }
    }

    myPixRequestsJob?.cancel()
    myPixRequestsJob = viewModelScope.launch {
      repo.observePixRequestsForUser(uid).collect { reqs ->
        _uiState.update { it.copy(myPixRequests = reqs) }
      }
    }

    if (isAdminUser) {
      adminDriversListJob?.cancel()
      adminDriversListJob = viewModelScope.launch {
        repo.observeAllAuthorizedDrivers().collect { list ->
          _uiState.update { it.copy(authorizedDriversList = list) }
        }
      }
      adminCommercesListJob?.cancel()
      adminCommercesListJob = viewModelScope.launch {
        repo.observeAllAuthorizedCommerces().collect { list ->
          _uiState.update { it.copy(authorizedCommercesList = list) }
        }
      }
      adminPixRequestsJob?.cancel()
      adminPixRequestsJob = viewModelScope.launch {
        repo.observeAllPixRequests().collect { list ->
          _uiState.update { it.copy(adminPixRequests = list) }
        }
      }
      adminAllDriversJob?.cancel()
      adminAllDriversJob = viewModelScope.launch {
        repo.observeAllDrivers().collect { list ->
          _uiState.update { it.copy(allDriversForAdmin = list) }
        }
      }
    }

    userProfileJob?.cancel()
    userProfileJob = viewModelScope.launch {
      repo.observeUserProfile(uid).collect { profile ->
        if (profile != null) {
          val resolvedName = profile.displayName.ifBlank { initialUserName.ifBlank { "Cliente" } }
          val profilePhoneDigits = profile.phone.filter { it.isDigit() }
          val currentPhoneDigits = _uiState.value.rider.phone.filter { it.isDigit() }
          val resolvedPhone = if (profilePhoneDigits.length >= 10) profilePhoneDigits else currentPhoneDigits
          if (resolvedPhone.length >= 10) {
            DriverPreferences.setClientPhone(getApplication(), resolvedPhone)
          }
          val liveSavedMode = DriverPreferences.getAppMode(getApplication())
          val canBeDriver = _uiState.value.isAuthorizedDriver
          val canBeCommerce = _uiState.value.isAuthorizedCommerce
          _uiState.update { state ->
            val nextRole =
              if (!hasExplicitRoleSelection && state.userRole == UserRole.Client) {
                when {
                  isAdminUser && liveSavedMode == "admin" -> UserRole.SuperAdmin
                  canBeCommerce && (liveSavedMode == "commerce" || profile.role == "commerce") -> UserRole.CommerceAdmin
                  canBeDriver && (liveSavedMode == "driver" || profile.role == "driver") -> UserRole.DriverAdmin
                  else -> state.userRole
                }
              } else {
                state.userRole
              }
            state.copy(
              rider = state.rider.copy(id = uid, name = resolvedName, phone = resolvedPhone, email = normalizedEmail),
              userRole = nextRole,
              isUserProfileLoaded = true,
            )
          }
          syncDriverOnlineService()
        } else {
          _uiState.update { it.copy(isUserProfileLoaded = true) }
        }
      }
    }

    passengerFriendshipsJob?.cancel()
    passengerFriendshipsJob = viewModelScope.launch {
      repo.observeFriendshipsForPassenger(uid).collect { friendships ->
        val accepted = friendships.filter { it.status == "accepted" }
        val preferredId = _uiState.value.selectedFriendDriverId ?: savedLinkedDriverId
        val activeFriendship = accepted.firstOrNull { it.driverId == preferredId } ?: accepted.firstOrNull()

        _uiState.update { state ->
          state.copy(
            passengerFriendships = friendships,
            selectedFriendDriverId = activeFriendship?.driverId,
          )
        }

        if (activeFriendship != null) {
          observeLinkedDriver(activeFriendship.driverId)
        } else {
          linkedDriverJob?.cancel()
          linkedDriverJob = null
          _uiState.update { state ->
            if (state.userRole == UserRole.Client) {
              state.copy(linkedDriver = null)
            } else {
              state
            }
          }
        }
      }
    }

    driverFriendshipsJob?.cancel()
    driverFriendshipsJob = viewModelScope.launch {
      repo.observeFriendshipsForDriver(uid).collect { requests ->
        _uiState.update { it.copy(driverFriendships = requests) }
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
            pricePerKm = drv.pricePerKm,
            apkDownloadUrl = drv.apkDownloadUrl,
          )
          _uiState.update { state ->
            val info = drv.toDriverInfo()
            val shouldApplyToProducts = state.userRole == UserRole.DriverAdmin
            state.copy(
              myDriverProfile = drv,
              driverWhatsAppNumber = if (shouldApplyToProducts || state.driverWhatsAppNumber.isBlank()) drv.phone else state.driverWhatsAppNumber,
              apkDownloadUrl = drv.apkDownloadUrl.ifBlank { state.apkDownloadUrl },
              drivers = if (shouldApplyToProducts) listOf(info) else state.drivers,
              products = if (shouldApplyToProducts) {
                state.products.map {
                  it.copy(
                    driver = info,
                    blurb = "${info.vehicleModel} · R$ ${String.format(java.util.Locale("pt", "BR"), "%.2f", info.pricePerKm)}/km",
                  )
                }
              } else state.products,
            )
          }
        }
      }
    }

    driverRidesJob?.cancel()
    driverRidesJob = viewModelScope.launch {
      repo.observeRidesForDriver(uid).collect { rides ->
        val currentState = _uiState.value
        val pendingRides = rides.filter { it.status == "pending" }
        val firstPending = pendingRides.firstOrNull()
        val shouldAlert = firstPending != null &&
          currentState.userRole == UserRole.DriverAdmin &&
          currentState.isDriverOnline

        if (shouldAlert && firstPending != null) {
          alertedPendingRideIds.add(firstPending.id)
          RideAlertNotifier.startContinuousRideAlert(
            context = getApplication(),
            ride = firstPending,
            inForeground = isAppInForeground,
          )
        } else {
          RideAlertNotifier.stopAlert(getApplication())
        }

        _uiState.update { state ->
          val driverPast = if (state.userRole == UserRole.DriverAdmin) {
            rides.filter { it.status == "completed" }.map { it.toPastTrip() }
          } else {
            state.pastTrips
          }
          val nextPopup = when {
            shouldAlert && firstPending != null -> firstPending
            else -> null
          }
          state.copy(
            liveDriverRides = rides,
            pastTrips = if (state.userRole == UserRole.DriverAdmin) driverPast else state.pastTrips,
            incomingRidePopup = nextPopup,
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

    appReleaseJob?.cancel()
    appReleaseJob = viewModelScope.launch {
      repo.observeAppReleaseConfig().collect { config ->
        _uiState.update { it.copy(appReleaseConfig = config) }
        if (config != null) {
          checkForAppUpdate(manual = false)
        }
      }
    }

    commercesJob?.cancel()
    commercesJob = viewModelScope.launch {
      repo.observeAllCommerces().collect { list ->
        val mine =
          list.firstOrNull { it.commerceId == uid || it.id == uid }
            ?: if (normalizedEmail.isNotBlank()) {
              list.firstOrNull { it.ownerEmail.equals(normalizedEmail, ignoreCase = true) }
            } else {
              null
            }
        val targetOrdersId = mine?.commerceId?.ifBlank { mine.id } ?: uid
        _uiState.update {
          it.copy(
            commerces = list,
            myCommerceProfile = mine ?: it.myCommerceProfile,
          )
        }
        if (observedOrdersCommerceId != targetOrdersId) {
          observedOrdersCommerceId = targetOrdersId
          commerceOrdersJob?.cancel()
          commerceOrdersJob = viewModelScope.launch {
            repo.observeOrdersForCommerce(targetOrdersId).collect { orders ->
              _uiState.update { it.copy(liveCommerceOrders = orders) }
            }
          }
        }
      }
    }

    commerceItemsJob?.cancel()
    commerceItemsJob = viewModelScope.launch {
      repo.observeAllCommerceItems().collect { items ->
        _uiState.update { it.copy(allCommerceItems = items) }
      }
    }

    customerOrdersJob?.cancel()
    customerOrdersJob = viewModelScope.launch {
      repo.observeOrdersForCustomer(uid).collect { orders ->
        _uiState.update { it.copy(liveCustomerOrders = orders) }
      }
    }

    observedOrdersCommerceId = uid
    commerceOrdersJob?.cancel()
    commerceOrdersJob = viewModelScope.launch {
      repo.observeOrdersForCommerce(uid).collect { orders ->
        _uiState.update { it.copy(liveCommerceOrders = orders) }
      }
    }

    refreshAvailableDrivers()
    syncDriverOnlineService()

    val deepLink = extractCodeFromQrPayload(initialDeepLinkCode)
    if (deepLink.isNotEmpty()) {
      validateDriverCodeOrQr(deepLink, fromQr = true)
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
            val dest = state.selectedDestination
            val recalculatedBrl = if (dest != null && state.userRole == UserRole.Client) {
              Routes.estimateFareBrl(state.userCurrentCoordinate, dest.coordinate, drv.pricePerKm)
            } else null
            state.copy(
              linkedDriver = drv,
              driverWhatsAppNumber = if (state.userRole == UserRole.Client) drv.phone else state.driverWhatsAppNumber,
              drivers = if (state.userRole == UserRole.Client) listOf(info) else state.drivers,
              products = if (state.userRole == UserRole.Client) {
                state.products.map {
                  it.copy(
                    driver = info,
                    priceUsd = recalculatedBrl ?: it.priceUsd,
                    blurb = "${info.vehicleModel} · R$ ${String.format(java.util.Locale("pt", "BR"), "%.2f", info.pricePerKm)}/km",
                  )
                }
              } else state.products,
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

  // =====================================================================
  // Super-Admin Actions (sb4fun88@gmail.com only)
  // =====================================================================

  fun selectAdminTab(tab: AdminTab) {
    _uiState.update { it.copy(adminTab = tab) }
  }

  fun chooseSuperAdminMode() {
    if (!_uiState.value.isSuperAdmin) return
    hasExplicitRoleSelection = true
    DriverPreferences.saveAppMode(getApplication(), "admin")
    _uiState.update {
      it.copy(
        userRole = UserRole.SuperAdmin,
        appModeChosen = true,
        activeModal = ActiveSheetModal.None,
      )
    }
    syncDriverOnlineService()
  }

  fun approvePixRequest(req: FirestorePixRequest) {
    if (!_uiState.value.isSuperAdmin) return
    val repo = repository
    if (repo == null) {
      if (req.requestType == "commerce") {
        authorizeCommerceByAdmin(
          email = req.email,
          phone = req.phone,
          storeName = req.storeName,
          storeCategory = req.storeCategory.ifBlank { "food" },
        )
      } else {
        authorizeDriverByAdmin(req.email, req.phone)
      }
      _uiState.update { state ->
        state.copy(
          adminPixRequests = state.adminPixRequests.map {
            if (it.id == req.id) it.copy(status = "approved") else it
          },
        )
      }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isResolvingPixId = req.id, adminAuthNotice = null, adminCommerceAuthNotice = null) }
      val result = if (req.requestType == "commerce") {
        val authRes = repo.addAuthorizedCommerce(req.email, req.phone)
        if (authRes.isSuccess && req.storeName.isNotBlank()) {
          val normalized = req.email.trim().lowercase()
          val existing = _uiState.value.commerces.firstOrNull {
            it.ownerEmail.equals(normalized, ignoreCase = true)
          }
          val docId = existing?.commerceId?.ifBlank { existing.id }
            ?: repo.commerceDocIdForEmail(normalized)
          repo.saveCommerceProfile(
            FirestoreCommerce(
              id = docId,
              commerceId = docId,
              ownerEmail = normalized,
              name = req.storeName.trim(),
              category = req.storeCategory.ifBlank { "food" },
              description = existing?.description.orEmpty(),
              neighborhood = existing?.neighborhood?.ifBlank { "Matinhos" } ?: "Matinhos",
              address = existing?.address.orEmpty(),
              phone = req.phone.filter { it.isDigit() },
              pixKey = existing?.pixKey.orEmpty(),
              deliveryFeeBrl = existing?.deliveryFeeBrl ?: 5.0,
              etaMinutes = existing?.etaMinutes ?: 30,
              rating = existing?.rating ?: 5.0,
              isActive = true,
            ),
          )
        }
        authRes
      } else {
        repo.addAuthorizedDriver(req.email, req.phone)
      }
      result.onSuccess {
        repo.resolvePixRequest(req.id, "approved")
        _uiState.update {
          it.copy(
            isResolvingPixId = null,
            adminAuthNotice = if (req.requestType == "driver") "✓ PIX aprovado! Motorista ${req.email} liberado por 30 dias." else it.adminAuthNotice,
            adminCommerceAuthNotice = if (req.requestType == "commerce") "✓ PIX aprovado! Lojista ${req.email} liberado por 30 dias." else it.adminCommerceAuthNotice,
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isResolvingPixId = null,
            adminAuthNotice = err.localizedMessage ?: "Erro ao aprovar solicitação PIX.",
          )
        }
      }
    }
  }

  fun rejectPixRequest(req: FirestorePixRequest) {
    if (!_uiState.value.isSuperAdmin) return
    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        state.copy(
          adminPixRequests = state.adminPixRequests.map {
            if (it.id == req.id) it.copy(status = "rejected") else it
          },
        )
      }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isResolvingPixId = req.id) }
      repo.resolvePixRequest(req.id, "rejected")
        .onSuccess {
          _uiState.update { it.copy(isResolvingPixId = null) }
        }
        .onFailure {
          _uiState.update { it.copy(isResolvingPixId = null) }
        }
    }
  }

  fun authorizeDriverByAdmin(email: String, phone: String) {
    if (!_uiState.value.isSuperAdmin) {
      _uiState.update { it.copy(adminAuthNotice = "Apenas o administrador principal pode autorizar motoristas.") }
      return
    }
    val normalized = email.trim().lowercase()
    val cleanPhone = phone.filter { it.isDigit() }
    if (!normalized.contains("@") || !normalized.contains(".")) {
      _uiState.update { it.copy(adminAuthNotice = "Informe um e-mail Google válido do motorista.") }
      return
    }
    if (cleanPhone.length < 10) {
      _uiState.update { it.copy(adminAuthNotice = "Cadastro obrigatório: informe o telefone/WhatsApp do motorista com DDD (mín. 10 dígitos).") }
      return
    }
    val repo = repository
    if (repo == null) {
      val fakeAuth = FirestoreAuthorizedDriver(
        id = normalized,
        email = normalized,
        phone = cleanPhone,
        addedByEmail = UberFirestoreRepository.SUPER_ADMIN_EMAIL,
        isActive = true,
      )
      _uiState.update { state ->
        val updated = (listOf(fakeAuth) + state.authorizedDriversList.filter { it.email != normalized })
        state.copy(
          authorizedDriversList = updated,
          adminAuthNotice = "✓ PIX confirmado! Motorista $normalized liberado por 30 dias com sucesso.",
        )
      }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isSavingAuthorizedDriver = true, adminAuthNotice = null) }
      repo.addAuthorizedDriver(email, phone)
        .onSuccess {
          _uiState.update {
            it.copy(
              isSavingAuthorizedDriver = false,
              adminAuthNotice = "✓ PIX confirmado no banco! Motorista $normalized liberado por 30 dias.",
            )
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isSavingAuthorizedDriver = false,
              adminAuthNotice = err.localizedMessage ?: "Erro ao autorizar motorista.",
            )
          }
        }
    }
  }

  fun removeAuthorizedDriverByAdmin(email: String) {
    if (!_uiState.value.isSuperAdmin) return
    val repo = repository ?: return
    viewModelScope.launch {
      repo.deactivateAuthorizedDriver(email)
        .onSuccess {
          _uiState.update { it.copy(adminAuthNotice = "Acesso de motorista removido para $email.") }
        }
        .onFailure { err ->
          _uiState.update { it.copy(adminAuthNotice = err.localizedMessage ?: "Erro ao remover autorização.") }
        }
    }
  }

  fun authorizeCommerceByAdmin(
    email: String,
    phone: String,
    storeName: String = "",
    storeCategory: String = "food",
    storeNeighborhood: String = "Matinhos",
    deliveryFeeBrl: Double = 5.0,
  ) {
    if (!_uiState.value.isSuperAdmin) {
      _uiState.update { it.copy(adminCommerceAuthNotice = "Apenas o administrador principal pode autorizar lojistas.") }
      return
    }
    val normalized = email.trim().lowercase()
    val cleanPhone = phone.filter { it.isDigit() }
    if (!normalized.contains("@") || !normalized.contains(".")) {
      _uiState.update { it.copy(adminCommerceAuthNotice = "Informe um e-mail Google válido do lojista.") }
      return
    }
    if (cleanPhone.length < 10) {
      _uiState.update { it.copy(adminCommerceAuthNotice = "Cadastro obrigatório: informe o telefone/WhatsApp do lojista com DDD (mín. 10 dígitos).") }
      return
    }
    val cleanStoreName = storeName.trim()
    val repo = repository
    if (repo == null) {
      val fakeAuth = FirestoreAuthorizedCommerce(
        id = normalized,
        email = normalized,
        phone = cleanPhone,
        addedByEmail = UberFirestoreRepository.SUPER_ADMIN_EMAIL,
        isActive = true,
      )
      _uiState.update { state ->
        val updatedAuth = listOf(fakeAuth) + state.authorizedCommercesList.filter { it.email != normalized }
        val updatedCommerces = if (cleanStoreName.isNotBlank()) {
          val docId = state.commerces.firstOrNull { it.ownerEmail.equals(normalized, ignoreCase = true) }?.commerceId
            ?: "store_${normalized.hashCode().toUInt()}"
          val newStore = FirestoreCommerce(
            id = docId,
            commerceId = docId,
            ownerEmail = normalized,
            name = cleanStoreName,
            category = storeCategory,
            neighborhood = storeNeighborhood.ifBlank { "Matinhos" },
            phone = cleanPhone,
            deliveryFeeBrl = deliveryFeeBrl.coerceIn(0.0, 200.0),
            isActive = true,
          )
          listOf(newStore) + state.commerces.filterNot { it.commerceId == docId }
        } else {
          state.commerces
        }
        state.copy(
          authorizedCommercesList = updatedAuth,
          commerces = updatedCommerces,
          adminCommerceAuthNotice = if (cleanStoreName.isNotBlank()) {
            "✓ PIX confirmado! Lojista $normalized liberado e loja \"$cleanStoreName\" já visível aos clientes!"
          } else {
            "✓ PIX confirmado! Lojista $normalized liberado por 30 dias com sucesso."
          },
        )
      }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isSavingAuthorizedCommerce = true, adminCommerceAuthNotice = null) }
      repo.addAuthorizedCommerce(email, phone)
        .onSuccess {
          if (cleanStoreName.isNotBlank()) {
            val existingStore = _uiState.value.commerces.firstOrNull {
              it.ownerEmail.equals(normalized, ignoreCase = true)
            }
            val targetId = existingStore?.commerceId?.ifBlank { existingStore.id }
              ?: repo.commerceDocIdForEmail(normalized)
            val storePayload = FirestoreCommerce(
              id = targetId,
              commerceId = targetId,
              ownerEmail = normalized,
              name = cleanStoreName,
              category = storeCategory,
              description = existingStore?.description.orEmpty(),
              neighborhood = storeNeighborhood.trim().ifBlank { "Matinhos" },
              address = existingStore?.address.orEmpty(),
              phone = cleanPhone,
              pixKey = existingStore?.pixKey.orEmpty(),
              deliveryFeeBrl = deliveryFeeBrl.coerceIn(0.0, 200.0),
              etaMinutes = existingStore?.etaMinutes ?: 30,
              rating = existingStore?.rating ?: 5.0,
              isActive = true,
            )
            repo.saveCommerceProfile(storePayload)
              .onSuccess {
                _uiState.update {
                  it.copy(
                    isSavingAuthorizedCommerce = false,
                    adminCommerceAuthNotice = "✓ Lojista $normalized liberado e \"$cleanStoreName\" já publicada para clientes!",
                  )
                }
              }
              .onFailure { storeErr ->
                _uiState.update {
                  it.copy(
                    isSavingAuthorizedCommerce = false,
                    adminCommerceAuthNotice = "Lojista liberado, mas erro ao publicar loja: ${storeErr.localizedMessage}",
                  )
                }
              }
          } else {
            _uiState.update {
              it.copy(
                isSavingAuthorizedCommerce = false,
                adminCommerceAuthNotice = "✓ PIX confirmado! Lojista $normalized liberado (peça para cadastrar ou publique a loja abaixo p/ aparecer aos clientes).",
              )
            }
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isSavingAuthorizedCommerce = false,
              adminCommerceAuthNotice = err.localizedMessage ?: "Erro ao autorizar lojista.",
            )
          }
        }
    }
  }

  fun toggleCommerceActiveByAdmin(commerce: FirestoreCommerce, isActive: Boolean) {
    if (!_uiState.value.isSuperAdmin) return
    val id = commerce.commerceId.ifBlank { commerce.id }
    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        state.copy(commerces = state.commerces.map { if (it.commerceId == id || it.id == id) it.copy(isActive = isActive) else it })
      }
      return
    }
    viewModelScope.launch {
      repo.setCommerceActiveStatus(id, isActive)
    }
  }

  fun deleteCommerceByAdmin(commerce: FirestoreCommerce) {
    if (!_uiState.value.isSuperAdmin) return
    val id = commerce.commerceId.ifBlank { commerce.id }
    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        state.copy(commerces = state.commerces.filterNot { it.commerceId == id || it.id == id })
      }
      return
    }
    viewModelScope.launch {
      repo.deleteCommerce(id)
        .onSuccess {
          _uiState.update { it.copy(adminCommerceAuthNotice = "Loja \"${commerce.name}\" removida do catálogo.") }
        }
        .onFailure { err ->
          _uiState.update { it.copy(adminCommerceAuthNotice = err.localizedMessage ?: "Erro ao remover loja.") }
        }
    }
  }

  fun removeAuthorizedCommerceByAdmin(email: String) {
    if (!_uiState.value.isSuperAdmin) return
    val repo = repository ?: return
    viewModelScope.launch {
      repo.deactivateAuthorizedCommerce(email)
        .onSuccess {
          _uiState.update { it.copy(adminCommerceAuthNotice = "Acesso de lojista removido para $email.") }
        }
        .onFailure { err ->
          _uiState.update { it.copy(adminCommerceAuthNotice = err.localizedMessage ?: "Erro ao remover autorização de lojista.") }
        }
    }
  }

  // =====================================================================
  // App Auto-Updater (Firebase + Git Releases)
  // =====================================================================

  fun checkForAppUpdate(manual: Boolean = true) {
    viewModelScope.launch {
      if (manual) {
        _uiState.update { it.copy(isCheckingUpdate = true, updateStatusNotice = null) }
      } else {
        _uiState.update { it.copy(isCheckingUpdate = true) }
      }
      val release = AppUpdater.checkLatestUpdate(
        firebaseRelease = _uiState.value.appReleaseConfig,
        context = getApplication(),
      )
      if (release != null) {
        _uiState.update {
          it.copy(
            isCheckingUpdate = false,
            availableAppUpdate = release,
            updateStatusNotice = if (manual) "Nova atualização v${release.versionName} disponível." else it.updateStatusNotice,
          )
        }
      } else {
        _uiState.update {
          it.copy(
            isCheckingUpdate = false,
            availableAppUpdate = null,
            updateStatusNotice = if (manual) "Seu aplicativo já está atualizado (v${BuildConfig.VERSION_NAME})." else it.updateStatusNotice,
          )
        }
      }
    }
  }

  fun downloadAndInstallUpdate() {
    val update = _uiState.value.availableAppUpdate ?: return
    val ok = AppUpdater.startUpdateDownload(getApplication(), update)
    _uiState.update {
      it.copy(
        autoUpdateTriggeredVersion = update.versionCode,
        availableAppUpdate = null,
        updateStatusNotice =
          if (ok) "Baixando atualização v${update.versionName}. Acompanhe na barra de notificações e toque para instalar."
          else "Não foi possível iniciar o download da atualização.",
      )
    }
  }

  fun dismissUpdatePrompt() {
    _uiState.update { it.copy(availableAppUpdate = null) }
  }

  fun clearUpdateNotice() {
    _uiState.update { it.copy(updateStatusNotice = null) }
  }

  fun publishNextAppRelease(customNotes: String = "") {
    if (!_uiState.value.isSuperAdmin) return
    val currentRemoteCode = _uiState.value.appReleaseConfig?.versionCode ?: 0
    val nextCode = maxOf(BuildConfig.VERSION_CODE + 1, currentRemoteCode + 1)
    val nextName = "$nextCode.0"
    val defaultNotes = if (customNotes.isNotBlank()) customNotes else "Nova versão do Mytinhos pronta para atualizar."

    publishAppReleaseConfig(
      versionCode = nextCode,
      versionName = nextName,
      apkUrl = AppUpdater.DEFAULT_APK_RELEASE_URL,
      gitRepo = AppUpdater.DEFAULT_GIT_REPO,
      releaseNotes = defaultNotes,
      autoUpdateEnabled = false,
    )
  }

  fun publishAppReleaseConfig(
    versionCode: Int = (_uiState.value.appReleaseConfig?.versionCode ?: BuildConfig.VERSION_CODE) + 1,
    versionName: String = "$versionCode.0",
    apkUrl: String = AppUpdater.DEFAULT_APK_RELEASE_URL,
    gitRepo: String = AppUpdater.DEFAULT_GIT_REPO,
    releaseNotes: String = "Nova versão do Mytinhos pronta para atualizar.",
    autoUpdateEnabled: Boolean = false,
  ) {
    if (!_uiState.value.isSuperAdmin) return
    val nextCode = maxOf(versionCode, 1)
    val nextName = versionName.ifBlank { "$nextCode.0" }
    val finalApkUrl = AppUpdater.resolveReleaseApkUrl(apkUrl)
    val finalRepo = gitRepo.ifBlank { AppUpdater.DEFAULT_GIT_REPO }
    val finalNotes = releaseNotes.ifBlank { "Nova versão do Mytinhos pronta para atualizar." }

    val newRelease = FirestoreAppRelease(
      id = "latest",
      versionCode = nextCode,
      versionName = nextName,
      apkUrl = finalApkUrl,
      gitRepo = finalRepo,
      releaseNotes = finalNotes,
      autoUpdateEnabled = autoUpdateEnabled,
      updatedByEmail = normalizedEmail,
    )

    _uiState.update {
      it.copy(
        appReleaseConfig = newRelease,
        isSavingAppRelease = false,
        updateStatusNotice = "✓ Nova versão v$nextName publicada! Clientes e motoristas já podem atualizar.",
      )
    }

    val repo = repository ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isSavingAppRelease = true) }
      repo.publishAppReleaseConfig(
        versionCode = nextCode,
        versionName = nextName,
        apkUrl = finalApkUrl,
        gitRepo = finalRepo,
        releaseNotes = finalNotes,
        autoUpdateEnabled = autoUpdateEnabled,
        updatedByEmail = normalizedEmail,
      ).onSuccess {
        _uiState.update {
          it.copy(
            isSavingAppRelease = false,
            updateStatusNotice = "✓ Nova versão v$nextName publicada! Clientes e motoristas já podem atualizar.",
          )
        }
        checkForAppUpdate(manual = false)
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isSavingAppRelease = false,
            updateStatusNotice = err.localizedMessage ?: "Erro ao publicar atualização.",
          )
        }
      }
    }
  }

  // =====================================================================
  // Client Friend Code / QR Validation & Requests
  // =====================================================================

  fun handleDeepLinkCode(codeOrId: String) {
    val cleaned = extractCodeFromQrPayload(codeOrId)
    if (cleaned.isEmpty()) return
    _uiState.update { it.copy(pendingDeepLinkCode = cleaned) }
    validateDriverCodeOrQr(cleaned, fromQr = true)
  }

  fun refreshAvailableDrivers() {
    val repo = repository ?: return
    viewModelScope.launch {
      repo.listActiveDrivers().onSuccess { list ->
        _uiState.update { it.copy(availableDrivers = list) }
      }
    }
  }

  fun validateDriverCodeOrQr(rawCodeOrQr: String, fromQr: Boolean) {
    val cleaned = extractCodeFromQrPayload(rawCodeOrQr)
    if (cleaned.length < 4) {
      _uiState.update {
        it.copy(
          driverJoinError = "Digite ou escaneie um código válido (mínimo 4 caracteres).",
          validatedDriverForCode = null,
        )
      }
      return
    }
    val repo = repository ?: return
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isLinkingDriver = true,
          driverJoinError = null,
          friendRequestNotice = null,
        )
      }
      repo.findDriverByInviteCode(cleaned)
        .onSuccess { drv ->
          val resolved = drv ?: repo.getDriverById(rawCodeOrQr.trim()).getOrNull()
          if (resolved != null) {
            if (fromQr) {
              _uiState.update {
                it.copy(
                  validatedDriverForCode = resolved,
                  validatedAddedVia = "qrcode",
                )
              }
              sendFriendRequest(resolved, addedVia = "qrcode")
            } else {
              _uiState.update {
                it.copy(
                  isLinkingDriver = false,
                  validatedDriverForCode = resolved,
                  validatedAddedVia = "code",
                  driverJoinError = null,
                  friendRequestNotice = "Código validado! Confirme abaixo para adicionar ${resolved.name} como amigo.",
                )
              }
            }
          } else {
            _uiState.update {
              it.copy(
                isLinkingDriver = false,
                validatedDriverForCode = null,
                driverJoinError = "Nenhum motorista encontrado com o código \"$cleaned\".",
              )
            }
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isLinkingDriver = false,
              validatedDriverForCode = null,
              driverJoinError = err.localizedMessage ?: "Erro ao validar código.",
            )
          }
        }
    }
  }

  fun sendFriendRequest(driver: FirestoreDriver, addedVia: String) {
    val curState = _uiState.value
    if (curState.rider.phone.filter { it.isDigit() }.length < 10) {
      _uiState.update {
        it.copy(
          driverJoinError = "Cadastre seu telefone/WhatsApp com DDD antes de adicionar um motorista amigo.",
          clientPhoneNotice = "Cadastro obrigatório: informe seu telefone/WhatsApp com DDD.",
          activeModal = ActiveSheetModal.EditClientPhone,
        )
      }
      return
    }
    val repo = repository ?: return
    val uid = userId ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isLinkingDriver = true, driverJoinError = null) }
      val cur = _uiState.value
      repo.requestDriverFriendship(
        driver = driver,
        passengerId = uid,
        passengerName = cur.rider.name.ifBlank { cur.currentUserName },
        passengerEmail = cur.currentUserEmail,
        addedVia = addedVia,
      ).onSuccess { friendship ->
        val msg =
          if (friendship.status == "accepted") {
            "Você e ${driver.name} já são amigos! Pode pedir sua corrida."
          } else {
            "Pedido de amizade enviado para ${driver.name}! Aguardando o motorista aceitar."
          }
        _uiState.update {
          it.copy(
            isLinkingDriver = false,
            validatedDriverForCode = null,
            driverJoinError = null,
            friendRequestNotice = msg,
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isLinkingDriver = false,
            driverJoinError = err.localizedMessage ?: "Não foi possível enviar pedido de amizade.",
          )
        }
      }
    }
  }

  fun selectActiveDriverFriend(driverId: String) {
    val isAccepted = _uiState.value.acceptedDriverFriends.any { it.driverId == driverId }
    if (!isAccepted) return
    _uiState.update {
      it.copy(
        selectedFriendDriverId = driverId,
        activeModal = ActiveSheetModal.None,
      )
    }
    observeLinkedDriver(driverId)
  }

  fun acceptFriendRequest(friendship: FirestoreFriendship) {
    respondToFriendRequest(friendship, accept = true)
  }

  fun rejectFriendRequest(friendship: FirestoreFriendship) {
    respondToFriendRequest(friendship, accept = false)
  }

  private fun respondToFriendRequest(friendship: FirestoreFriendship, accept: Boolean) {
    val docId = friendship.id.ifBlank { friendship.friendshipId }.ifBlank {
      if (friendship.driverId.isNotBlank() && friendship.passengerId.isNotBlank()) {
        "${friendship.driverId}_${friendship.passengerId}"
      } else ""
    }
    if (docId.isBlank()) {
      _uiState.update { it.copy(firebaseSyncError = "Não foi possível identificar o pedido de amizade.") }
      return
    }
    val nextStatus = if (accept) "accepted" else "rejected"
    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        state.copy(
          driverFriendships = state.driverFriendships.map {
            if (it.id == friendship.id || it.friendshipId == friendship.friendshipId) it.copy(status = nextStatus) else it
          },
          firebaseSyncError = null,
        )
      }
      return
    }
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          busyFriendshipIds = it.busyFriendshipIds + docId,
          firebaseSyncError = null,
        )
      }
      repo.respondToFriendship(docId, accept = accept)
        .onSuccess {
          _uiState.update { state ->
            state.copy(
              busyFriendshipIds = state.busyFriendshipIds - docId,
              driverFriendships = state.driverFriendships.map { item ->
                val itemDocId = item.id.ifBlank { item.friendshipId }
                if (itemDocId == docId) item.copy(status = nextStatus) else item
              },
              firebaseSyncError = null,
            )
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              busyFriendshipIds = it.busyFriendshipIds - docId,
              firebaseSyncError = "Erro ao ${if (accept) "aceitar" else "recusar"} amigo: ${err.localizedMessage ?: "tente novamente."}",
            )
          }
        }
    }
  }

  fun chooseDriverMode() {
    if (!_uiState.value.isAuthorizedDriver) {
      _uiState.update {
        it.copy(
          userRole = UserRole.Client,
          driverJoinError = "Apenas motoristas autorizados por ${UberFirestoreRepository.SUPER_ADMIN_EMAIL} podem acessar o painel.",
        )
      }
      return
    }
    hasExplicitRoleSelection = true
    DriverPreferences.saveAppMode(getApplication(), "driver")
    _uiState.update {
      it.copy(
        userRole = UserRole.DriverAdmin,
        appModeChosen = true,
        driverJoinError = null,
        activeModal = ActiveSheetModal.None,
      )
    }
    syncDriverOnlineService()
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

  fun openCommerceEntry() {
    if (!_uiState.value.isAuthorizedCommerce) {
      _uiState.update { it.copy(activeModal = ActiveSheetModal.BecomeCommerceCheckout) }
    } else {
      chooseCommerceMode()
    }
  }

  fun chooseCommerceMode() {
    if (!_uiState.value.isAuthorizedCommerce) {
      _uiState.update {
        it.copy(
          userRole = UserRole.Client,
          commerceNotice = "Plano Lojista de R$ 50/mês via PIX necessário para acessar o painel da loja.",
          activeModal = ActiveSheetModal.BecomeCommerceCheckout,
        )
      }
      return
    }
    hasExplicitRoleSelection = true
    DriverPreferences.saveAppMode(getApplication(), "commerce")
    val hasProfile = _uiState.value.myCommerceProfile != null
    _uiState.update {
      it.copy(
        userRole = UserRole.CommerceAdmin,
        commerceTab = if (hasProfile) it.commerceTab else CommerceTab.Profile,
        appModeChosen = true,
        activeModal = ActiveSheetModal.None,
      )
    }
    syncDriverOnlineService()
    val uid = userId
    if (repository != null && uid != null) {
      viewModelScope.launch {
        repository.saveUserProfile(
          uid = uid,
          displayName = _uiState.value.currentUserName.ifBlank { _uiState.value.rider.name },
          phone = _uiState.value.myCommerceProfile?.phone ?: _uiState.value.rider.phone,
          role = "commerce",
        )
      }
    }
  }

  fun selectCommerceTab(tab: CommerceTab) {
    _uiState.update { it.copy(commerceTab = tab) }
  }

  fun setServiceSection(section: AppServiceSection) {
    _uiState.update { state ->
      val nextCat = when (section) {
        AppServiceSection.Hotels -> CommerceCategoryFilter.Hotel
        AppServiceSection.Delivery -> if (state.selectedCommerceCategory == CommerceCategoryFilter.Hotel) CommerceCategoryFilter.All else state.selectedCommerceCategory
        AppServiceSection.Rides -> state.selectedCommerceCategory
      }
      state.copy(selectedServiceSection = section, selectedCommerceCategory = nextCat)
    }
  }

  fun setCommerceCategoryFilter(filter: CommerceCategoryFilter) {
    _uiState.update {
      it.copy(
        selectedCommerceCategory = filter,
        selectedServiceSection = if (filter == CommerceCategoryFilter.Hotel) AppServiceSection.Hotels else AppServiceSection.Delivery,
      )
    }
  }

  fun setCommerceSearchQuery(query: String) {
    _uiState.update { it.copy(commerceSearchQuery = query) }
  }

  fun openCommerceDirectory(filter: CommerceCategoryFilter = CommerceCategoryFilter.All) {
    hasExplicitRoleSelection = true
    DriverPreferences.saveAppMode(getApplication(), "passenger")
    _uiState.update {
      it.copy(
        userRole = UserRole.Client,
        ridePhase = RidePhase.None,
        activeTab = MainTab.Services,
        selectedServiceSection = if (filter == CommerceCategoryFilter.Hotel) AppServiceSection.Hotels else AppServiceSection.Delivery,
        selectedCommerceCategory = filter,
      )
    }
  }

  fun openRidesServicesSection() {
    hasExplicitRoleSelection = true
    DriverPreferences.saveAppMode(getApplication(), "passenger")
    _uiState.update {
      it.copy(
        userRole = UserRole.Client,
        ridePhase = RidePhase.None,
        activeTab = MainTab.Services,
        selectedServiceSection = AppServiceSection.Rides,
      )
    }
  }

  fun clearCommerceNotice() {
    _uiState.update { it.copy(commerceNotice = null) }
  }

  fun saveCommerceProfile(
    name: String,
    category: String,
    description: String,
    neighborhood: String,
    address: String,
    phone: String,
    pixKey: String,
    deliveryFeeBrl: Double,
    etaMinutes: Int,
    isActive: Boolean,
    imageUrl: String? = null,
    bannerUrl: String? = null,
  ) {
    if (!_uiState.value.isAuthorizedCommerce) {
      _uiState.update {
        it.copy(
          commerceNotice = "Plano Lojista de R$ 50/mês via PIX necessário para cadastrar loja.",
          activeModal = ActiveSheetModal.BecomeCommerceCheckout,
        )
      }
      return
    }
    val cleanName = name.trim()
    val cleanPhone = phone.filter { it.isDigit() }
    if (cleanName.isBlank()) {
      _uiState.update { it.copy(commerceNotice = "Informe o nome do comércio, lanchonete, loja ou pousada.") }
      return
    }
    if (cleanPhone.length < 10) {
      _uiState.update { it.copy(commerceNotice = "Cadastro obrigatório: informe um WhatsApp válido com DDD (mín. 10 dígitos).") }
      return
    }
    if (_uiState.value.rider.phone.filter { it.isDigit() }.length < 10) {
      DriverPreferences.setClientPhone(getApplication(), cleanPhone)
      _uiState.update { state -> state.copy(rider = state.rider.copy(phone = cleanPhone)) }
    }
    val uid = userId ?: "local_commerce"
    val existingProfile = _uiState.value.myCommerceProfile
    val targetCommerceId = existingProfile?.commerceId?.ifBlank { existingProfile.id } ?: uid
    val targetOwnerEmail = existingProfile?.ownerEmail?.ifBlank { normalizedEmail } ?: normalizedEmail
    val resolvedImageUrl = (imageUrl ?: existingProfile?.imageUrl ?: "").trim().take(65000)
    val resolvedBannerUrl = (bannerUrl ?: existingProfile?.bannerUrl ?: "").trim().take(65000)
    val commerce = FirestoreCommerce(
      id = targetCommerceId,
      commerceId = targetCommerceId,
      ownerEmail = targetOwnerEmail,
      name = cleanName,
      category = category,
      description = description.trim(),
      neighborhood = neighborhood.trim().ifBlank { "Matinhos" },
      address = address.trim(),
      phone = cleanPhone,
      pixKey = pixKey.trim(),
      imageUrl = resolvedImageUrl,
      bannerUrl = resolvedBannerUrl,
      deliveryFeeBrl = deliveryFeeBrl.coerceIn(0.0, 200.0),
      etaMinutes = etaMinutes.coerceIn(5, 240),
      rating = existingProfile?.rating ?: 5.0,
      isActive = isActive,
    )

    hasExplicitRoleSelection = true
    DriverPreferences.saveAppMode(getApplication(), "commerce")

    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        val others = state.commerces.filterNot { it.commerceId == targetCommerceId }
        state.copy(
          myCommerceProfile = commerce,
          commerces = listOf(commerce) + others,
          userRole = UserRole.CommerceAdmin,
          activeModal = ActiveSheetModal.None,
          commerceNotice = "✓ Loja $cleanName publicada e já visível para os clientes!",
        )
      }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingCommerce = true, commerceNotice = null) }
      repo.saveCommerceProfile(commerce)
        .onSuccess { saved ->
          _uiState.update { state ->
            val others = state.commerces.filterNot { it.commerceId == saved.commerceId }
            state.copy(
              isSavingCommerce = false,
              myCommerceProfile = saved,
              commerces = listOf(saved) + others,
              userRole = UserRole.CommerceAdmin,
              activeModal = ActiveSheetModal.None,
              commerceNotice = "✓ Loja $cleanName publicada e já visível para os clientes no Mytinhos!",
            )
          }
          repo.saveUserProfile(
            uid = uid,
            displayName = _uiState.value.currentUserName.ifBlank { _uiState.value.rider.name },
            phone = cleanPhone,
            role = "commerce",
            linkedDriverId = _uiState.value.linkedDriver?.driverId.orEmpty(),
          )
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isSavingCommerce = false,
              commerceNotice = err.localizedMessage ?: "Erro ao salvar loja.",
            )
          }
        }
    }
  }

  fun addCommerceItem(
    name: String,
    description: String,
    priceBrl: Double,
    itemType: String,
    categoryName: String = "",
    imageUrl: String = "",
  ) {
    if (!_uiState.value.isAuthorizedCommerce) {
      _uiState.update {
        it.copy(
          commerceNotice = "Plano Lojista de R$ 50/mês necessário para publicar itens.",
          activeModal = ActiveSheetModal.BecomeCommerceCheckout,
        )
      }
      return
    }
    val cleanName = name.trim()
    if (cleanName.isBlank()) {
      _uiState.update { it.copy(commerceNotice = "Informe o nome do produto, prato, bebida ou quarto.") }
      return
    }
    val myCommerce = _uiState.value.myCommerceProfile
    if (myCommerce == null) {
      _uiState.update {
        it.copy(
          commerceTab = CommerceTab.Profile,
          commerceNotice = "Primeiro preencha e salve os dados da sua loja na aba Minha Loja para aparecer aos clientes!",
        )
      }
      return
    }
    val targetCommerceId = myCommerce.commerceId.ifBlank { myCommerce.id }.ifBlank { userId ?: "local_commerce" }
    val storeName = myCommerce.name
    val item = FirestoreCommerceItem(
      id = "item_${System.currentTimeMillis()}",
      commerceId = targetCommerceId,
      commerceName = storeName,
      itemType = itemType,
      categoryName = categoryName.trim().ifBlank { defaultCategoryLabel(itemType) }.take(60),
      name = cleanName,
      description = description.trim(),
      imageUrl = imageUrl.trim().take(65000),
      priceBrl = priceBrl.coerceAtLeast(0.0),
      isAvailable = true,
    )

    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        state.copy(
          allCommerceItems = listOf(item) + state.allCommerceItems,
          commerceNotice = "✓ Item \"$cleanName\" adicionado!",
        )
      }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingCommerce = true, commerceNotice = null) }
      repo.addCommerceItem(item)
        .onSuccess {
          _uiState.update {
            it.copy(
              isSavingCommerce = false,
              commerceNotice = "✓ \"$cleanName\" publicado no catálogo!",
            )
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isSavingCommerce = false,
              commerceNotice = err.localizedMessage ?: "Erro ao adicionar item.",
            )
          }
        }
    }
  }

  fun updateCommerceItemDetails(
    itemId: String,
    name: String,
    description: String,
    priceBrl: Double,
    categoryName: String,
    imageUrl: String,
  ) {
    val cleanName = name.trim()
    if (cleanName.isBlank()) return
    val cleanCat = categoryName.trim().take(60)
    val cleanImg = imageUrl.trim().take(65000)
    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        state.copy(
          allCommerceItems = state.allCommerceItems.map {
            if (it.id == itemId) {
              it.copy(
                name = cleanName,
                description = description.trim(),
                priceBrl = priceBrl.coerceAtLeast(0.0),
                categoryName = cleanCat,
                imageUrl = cleanImg,
              )
            } else {
              it
            }
          },
          commerceNotice = "✓ Item \"$cleanName\" atualizado!",
        )
      }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isSavingCommerce = true) }
      repo.updateCommerceItem(itemId, cleanName, description.trim(), priceBrl.coerceAtLeast(0.0), cleanCat, cleanImg)
        .onSuccess {
          _uiState.update {
            it.copy(
              isSavingCommerce = false,
              commerceNotice = "✓ Item \"$cleanName\" atualizado!",
            )
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isSavingCommerce = false,
              commerceNotice = err.localizedMessage ?: "Erro ao atualizar item.",
            )
          }
        }
    }
  }

  fun importCatalogFromUrl(url: String, sourcePlatform: String) {
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isImportingCatalog = true,
          catalogImportError = null,
          catalogImportResult = null,
        )
      }
      CatalogImporter.importFromUrl(url, sourcePlatform)
        .onSuccess { result ->
          _uiState.update {
            it.copy(
              isImportingCatalog = false,
              catalogImportResult = result,
              catalogImportError = result.warning,
            )
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isImportingCatalog = false,
              catalogImportError = err.localizedMessage ?: "Não foi possível importar o link.",
            )
          }
        }
    }
  }

  fun parsePastedCatalog(rawText: String, sourcePlatform: String) {
    val parsed = CatalogImporter.parseRawCatalogInput(rawText, sourcePlatform)
    _uiState.update {
      it.copy(
        isImportingCatalog = false,
        catalogImportResult = if (parsed.items.isNotEmpty()) parsed else null,
        catalogImportError = parsed.warning,
      )
    }
  }

  fun toggleImportedItemSelection(tempId: String) {
    _uiState.update { state ->
      val current = state.catalogImportResult ?: return@update state
      state.copy(
        catalogImportResult = current.copy(
          items = current.items.map {
            if (it.tempId == tempId) it.copy(selected = !it.selected) else it
          },
        ),
      )
    }
  }

  fun setAllImportedItemsSelected(selected: Boolean) {
    _uiState.update { state ->
      val current = state.catalogImportResult ?: return@update state
      state.copy(
        catalogImportResult = current.copy(
          items = current.items.map { it.copy(selected = selected) },
        ),
      )
    }
  }

  fun clearCatalogImportPreview() {
    _uiState.update {
      it.copy(
        isImportingCatalog = false,
        catalogImportResult = null,
        catalogImportError = null,
      )
    }
  }

  fun commitImportedCatalog(itemType: String) {
    if (!_uiState.value.isAuthorizedCommerce) {
      _uiState.update { it.copy(commerceNotice = "Plano Lojista de R$ 50/mês necessário.") }
      return
    }
    val myCommerce = _uiState.value.myCommerceProfile
    if (myCommerce == null) {
      _uiState.update {
        it.copy(
          commerceTab = CommerceTab.Profile,
          commerceNotice = "Primeiro salve o perfil da sua loja na aba Minha Loja para importar o cardápio.",
        )
      }
      return
    }
    val importResult = _uiState.value.catalogImportResult ?: return
    val selectedItems = importResult.items.filter { it.selected }
    if (selectedItems.isEmpty()) {
      _uiState.update { it.copy(catalogImportError = "Selecione pelo menos 1 item para importar.") }
      return
    }

    val targetCommerceId = myCommerce.commerceId.ifBlank { myCommerce.id }.ifBlank { userId ?: "local_commerce" }
    val storeName = myCommerce.name
    val nowMs = System.currentTimeMillis()
    val payloadItems = selectedItems.mapIndexed { idx, imp ->
      FirestoreCommerceItem(
        id = "imp_${nowMs}_$idx",
        commerceId = targetCommerceId,
        commerceName = storeName,
        itemType = itemType,
        categoryName = imp.categoryName.ifBlank { defaultCategoryLabel(itemType) }.take(60),
        name = imp.name.take(100),
        description = imp.description.take(240),
        imageUrl = imp.imageUrl.take(65000),
        priceBrl = imp.priceBrl.coerceAtLeast(0.0),
        isAvailable = true,
      )
    }

    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        state.copy(
          allCommerceItems = payloadItems + state.allCommerceItems,
          catalogImportResult = null,
          catalogImportError = null,
          commerceNotice = "✓ ${payloadItems.size} item(ns) importado(s) do ${importResult.sourceLabel}!",
        )
      }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingCommerce = true, catalogImportError = null) }
      // If store didn't have logo/banner yet and import found one, enrich store profile automatically
      val importedBanner = importResult.storeBannerUrl
      val importedLogo = importResult.storeLogoUrl
      if ((myCommerce.bannerUrl.isBlank() && importedBanner.isNotBlank()) ||
        (myCommerce.imageUrl.isBlank() && importedLogo.isNotBlank())
      ) {
        val enrichedStore = myCommerce.copy(
          imageUrl = myCommerce.imageUrl.ifBlank { importedLogo },
          bannerUrl = myCommerce.bannerUrl.ifBlank { importedBanner },
        )
        repo.saveCommerceProfile(enrichedStore)
      }

      repo.addCommerceItemsBatch(payloadItems)
        .onSuccess {
          _uiState.update {
            it.copy(
              isSavingCommerce = false,
              catalogImportResult = null,
              catalogImportError = null,
              commerceNotice = "✓ ${payloadItems.size} item(ns) importado(s) para o catálogo!",
            )
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isSavingCommerce = false,
              catalogImportError = err.localizedMessage ?: "Erro ao salvar itens importados.",
            )
          }
        }
    }
  }

  private fun defaultCategoryLabel(itemType: String): String = when (itemType) {
    "drink" -> "Bebidas"
    "grocery" -> "Mercearia"
    "room" -> "Quartos & Suítes"
    "service" -> "Produtos"
    else -> "Destaques"
  }

  fun toggleCommerceItemAvailability(itemId: String, available: Boolean) {
    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        state.copy(
          allCommerceItems = state.allCommerceItems.map {
            if (it.id == itemId) it.copy(isAvailable = available) else it
          },
        )
      }
      return
    }
    viewModelScope.launch {
      repo.toggleCommerceItemAvailability(itemId, available)
    }
  }

  fun deleteCommerceItem(itemId: String) {
    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        state.copy(allCommerceItems = state.allCommerceItems.filterNot { it.id == itemId })
      }
      return
    }
    viewModelScope.launch {
      repo.deleteCommerceItem(itemId)
    }
  }

  fun placeCommerceOrder(
    commerce: FirestoreCommerce,
    orderType: String,
    itemsSummary: String,
    totalBrl: Double,
    deliveryAddress: String,
    checkInDate: String = "",
    checkOutDate: String = "",
    guestsCount: Int = 1,
    notes: String = "",
    paymentMethod: String = "Pix Direto",
    needsDriverDelivery: Boolean = false,
  ) {
    val customerPhone = _uiState.value.rider.phone.filter { it.isDigit() }
    if (customerPhone.length < 10) {
      _uiState.update {
        it.copy(
          commerceNotice = "Cadastro obrigatório: informe seu telefone/WhatsApp com DDD antes de fazer pedidos.",
          clientPhoneNotice = "Informe seu telefone/WhatsApp com DDD para que a loja possa falar com você.",
          activeModal = ActiveSheetModal.EditClientPhone,
        )
      }
      return
    }
    val uid = userId ?: _uiState.value.rider.id
    val order = FirestoreCommerceOrder(
      id = "ord_${System.currentTimeMillis()}",
      customerId = uid,
      customerName = _uiState.value.rider.name.ifBlank { "Cliente Matinhos" },
      customerPhone = customerPhone,
      commerceId = commerce.commerceId.ifBlank { commerce.id },
      commerceName = commerce.name,
      commerceCategory = commerce.category,
      orderType = orderType,
      itemsSummary = itemsSummary,
      totalBrl = totalBrl.coerceAtLeast(0.0),
      deliveryAddress = deliveryAddress.ifBlank { _uiState.value.userCurrentLocationName },
      checkInDate = checkInDate.trim(),
      checkOutDate = checkOutDate.trim(),
      guestsCount = guestsCount.coerceIn(1, 20),
      notes = notes.trim(),
      paymentMethod = paymentMethod,
      needsDriverDelivery = needsDriverDelivery,
      status = "pending",
    )

    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        state.copy(
          liveCustomerOrders = listOf(order) + state.liveCustomerOrders,
          liveCommerceOrders = listOf(order) + state.liveCommerceOrders,
          activeModal = ActiveSheetModal.None,
          activeTab = MainTab.Activity,
          commerceNotice = if (orderType == "reservation") {
            "✓ Reserva solicitada em ${commerce.name}! Acompanhe na aba Atividade."
          } else {
            "✓ Pedido enviado para ${commerce.name}! Acompanhe na aba Atividade."
          },
        )
      }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingCommerce = true, commerceNotice = null) }
      repo.createCommerceOrder(order)
        .onSuccess {
          _uiState.update {
            it.copy(
              isSavingCommerce = false,
              activeModal = ActiveSheetModal.None,
              activeTab = MainTab.Activity,
              commerceNotice = if (orderType == "reservation") {
                "✓ Reserva enviada para ${commerce.name}!"
              } else {
                "✓ Pedido enviado para ${commerce.name}!"
              },
            )
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isSavingCommerce = false,
              commerceNotice = err.localizedMessage ?: "Erro ao enviar pedido.",
            )
          }
        }
    }
  }

  fun updateCommerceOrderStatus(orderId: String, newStatus: String) {
    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        state.copy(
          liveCommerceOrders = state.liveCommerceOrders.map { if (it.id == orderId) it.copy(status = newStatus) else it },
          liveCustomerOrders = state.liveCustomerOrders.map { if (it.id == orderId) it.copy(status = newStatus) else it },
        )
      }
      return
    }
    viewModelScope.launch {
      repo.updateCommerceOrderStatus(orderId, newStatus)
        .onFailure { err ->
          _uiState.update {
            it.copy(commerceNotice = err.localizedMessage ?: "Erro ao atualizar status do pedido.")
          }
        }
    }
  }

  private fun syncDriverOnlineService() {
    val repo = repository ?: return
    val uid = userId ?: return
    val state = _uiState.value
    if (state.userRole == UserRole.DriverAdmin && state.isDriverOnline) {
      DriverOnlineService.start(getApplication(), uid)
    } else {
      DriverOnlineService.stop(getApplication())
    }
  }

  fun openRoleSelection() {
    refreshAvailableDrivers()
    _uiState.update { it.copy(activeModal = ActiveSheetModal.ManageFriends, ridePhase = RidePhase.None) }
  }

  fun fetchDeviceLocation(context: Context) {
    if (!LocationService.hasLocationPermission(context)) {
      _uiState.update { state ->
        state.copy(
          isFetchingGps = false,
          gpsErrorNotice = "Permissão de localização necessária para obter GPS.",
        )
      }
      return
    }
    gpsFetchJob?.cancel()
    gpsFetchJob = viewModelScope.launch {
      _uiState.update {
        it.copy(
          isFetchingGps = true,
          gpsErrorNotice = null,
          userCurrentLocationName = "Obtendo coordenadas GPS...",
        )
      }
      val gpsResult = LocationService.getCurrentLocationDetails(context)
      if (gpsResult != null) {
        val gpsCoord = gpsResult.coordinate
        val coordsText = LocationService.formatCoordinates(gpsCoord.lat, gpsCoord.lon)
        applyPickupCoordinateAndRecalculate(
          coord = gpsCoord,
          displayName = "GPS: $coordsText",
          accuracyMeters = gpsResult.accuracyMeters,
          isRealGps = true,
        )
        val uid = userId
        if (repository != null && uid != null && _uiState.value.isAuthorizedDriver && _uiState.value.myDriverProfile != null) {
          repository.updateDriverLocation(uid, gpsCoord.lat, gpsCoord.lon)
        }
        val reverseResult = LocationService.reverseGeocodeWithDetails(context, gpsCoord.lat, gpsCoord.lon)
        _uiState.update { state ->
          // Keep exact GPS coordinate untouched; update only the human-readable address label
          if (state.userCurrentCoordinate == gpsCoord && state.hasRealGpsLocation) {
            state.copy(
              userCurrentLocationName = reverseResult.displayAddress.ifBlank { "GPS: $coordsText" },
              userCurrentCoordsLabel = coordsText,
              isFetchingGps = false,
            )
          } else {
            state.copy(isFetchingGps = false)
          }
        }
      } else {
        _uiState.update { state ->
          state.copy(
            isFetchingGps = false,
            userCurrentLocationName = if (state.hasRealGpsLocation) state.userCurrentLocationName else "GPS indisponível (use Editar ou ative o GPS)",
            gpsErrorNotice = "Não foi possível obter o GPS exato. Verifique se o GPS do aparelho está ligado.",
          )
        }
      }
    }
  }

  private fun applyPickupCoordinateAndRecalculate(
    coord: LatLng,
    displayName: String,
    accuracyMeters: Float?,
    isRealGps: Boolean,
  ) {
    _uiState.update { state ->
      val dest = state.selectedDestination
      val updatedRoute = if (dest != null) {
        Routes.routeForDestination(dest.id, dest.coordinate, coord)
      } else {
        state.activeRoutePoints
      }
      val ratePerKm = state.linkedDriver?.pricePerKm ?: state.selectedProduct.driver.pricePerKm
      val updatedProducts = if (dest != null) {
        val estimatedBrl = Routes.estimateFareBrl(coord, dest.coordinate, ratePerKm)
        state.products.map { it.copy(priceUsd = estimatedBrl) }
      } else {
        state.products
      }
      state.copy(
        userCurrentCoordinate = coord,
        userCurrentLocationName = displayName,
        userCurrentCoordsLabel = LocationService.formatCoordinates(coord.lat, coord.lon),
        userCurrentAccuracyMeters = accuracyMeters,
        hasRealGpsLocation = isRealGps,
        isFetchingGps = false,
        gpsErrorNotice = null,
        isEditingPickup = false,
        pickupSearchQuery = "",
        pickupSearchResults = emptyList(),
        isSearchingPickupApi = false,
        activeRoutePoints = updatedRoute,
        products = updatedProducts,
      )
    }
  }

  fun toggleEditPickup(editing: Boolean) {
    _uiState.update {
      it.copy(
        isEditingPickup = editing,
        pickupSearchQuery = if (editing) "" else it.pickupSearchQuery,
        pickupSearchResults = if (editing) emptyList() else it.pickupSearchResults,
        isSearchingPickupApi = false,
      )
    }
  }

  fun updatePickupSearchQuery(query: String) {
    _uiState.update { it.copy(pickupSearchQuery = query) }
    pickupSearchJob?.cancel()
    val q = query.trim()
    if (q.length < 2) {
      _uiState.update { it.copy(pickupSearchResults = emptyList(), isSearchingPickupApi = false) }
      return
    }
    pickupSearchJob = viewModelScope.launch {
      _uiState.update { it.copy(isSearchingPickupApi = true) }
      delay(350L)
      val bias = _uiState.value.userCurrentCoordinate
      val results = LocationService.searchAddresses(q, biasCoord = bias)
      _uiState.update { it.copy(pickupSearchResults = results, isSearchingPickupApi = false) }
    }
  }

  fun selectPickupPlace(place: Place) {
    pickupSearchJob?.cancel()
    applyPickupCoordinateAndRecalculate(
      coord = place.coordinate,
      displayName = place.name.ifBlank { place.address },
      accuracyMeters = null,
      isRealGps = false,
    )
  }

  fun selectTab(tab: MainTab) {
    _uiState.update { it.copy(activeTab = tab) }
  }

  fun setDispatchMode(mode: DispatchMode) {
    _uiState.update { it.copy(dispatchMode = mode) }
  }

  fun setUserRole(role: UserRole) {
    if (role == UserRole.DriverAdmin && !_uiState.value.isAuthorizedDriver) {
      _uiState.update { it.copy(userRole = UserRole.Client) }
      return
    }
    if (role == UserRole.CommerceAdmin && !_uiState.value.isAuthorizedCommerce) {
      _uiState.update {
        it.copy(
          userRole = UserRole.Client,
          activeModal = ActiveSheetModal.BecomeCommerceCheckout,
        )
      }
      return
    }
    if (role == UserRole.SuperAdmin && !_uiState.value.isSuperAdmin) {
      return
    }
    hasExplicitRoleSelection = true
    val modeStr = when (role) {
      UserRole.DriverAdmin -> "driver"
      UserRole.CommerceAdmin -> "commerce"
      UserRole.SuperAdmin -> "admin"
      UserRole.Client -> "passenger"
    }
    DriverPreferences.saveAppMode(getApplication(), modeStr)
    _uiState.update {
      it.copy(
        userRole = role,
        commerceTab = if (role == UserRole.CommerceAdmin && it.myCommerceProfile == null) CommerceTab.Profile else it.commerceTab,
        appModeChosen = true,
        activeModal = ActiveSheetModal.None,
      )
    }
    syncDriverOnlineService()
    val uid = userId
    if (repository != null && uid != null && modeStr != "admin") {
      viewModelScope.launch {
        repository.saveUserProfile(
          uid = uid,
          displayName = _uiState.value.currentUserName.ifBlank { _uiState.value.rider.name },
          phone = _uiState.value.rider.phone,
          role = modeStr,
        )
      }
    }
  }

  fun purchaseDriverPlan() {
    hasExplicitRoleSelection = true
    val expiresAt = System.currentTimeMillis() + 30L * 24 * 3600 * 1000L
    DriverPreferences.setDriverPlanExpiresAt(getApplication(), expiresAt)
    _uiState.update { state ->
      state.copy(
        isAuthorizedDriver = true,
        userRole = UserRole.DriverAdmin,
        activeModal = ActiveSheetModal.None,
        rideStatusNotice = "PIX confirmado! 30 dias como motorista liberados com sucesso.",
      )
    }
    DriverPreferences.saveAppMode(getApplication(), "driver")
    syncDriverOnlineService()
    val uid = userId
    if (repository != null && uid != null) {
      viewModelScope.launch {
        try {
          repository.saveUserProfile(
            uid = uid,
            displayName = _uiState.value.rider.name,
            phone = _uiState.value.rider.phone,
            role = "driver",
            linkedDriverId = _uiState.value.linkedDriver?.driverId.orEmpty(),
          )
        } catch (_: Exception) {}
      }
    }
  }

  fun requestDriverActivationViaPix(phone: String = "") {
    val cleanPhone = phone.filter { it.isDigit() }.ifBlank { _uiState.value.rider.phone.filter { it.isDigit() } }
    if (cleanPhone.length < 10) {
      _uiState.update {
        it.copy(driverPixRequestNotice = "Obrigatório informar seu telefone/WhatsApp com DDD (mín. 10 dígitos) antes de solicitar.")
      }
      return
    }
    DriverPreferences.setClientPhone(getApplication(), cleanPhone)
    _uiState.update { state ->
      state.copy(
        rider = state.rider.copy(phone = state.rider.phone.ifBlank { cleanPhone }),
        driverWhatsAppNumber = cleanPhone,
      )
    }
    val notice = "✓ Solicitação enviada! O administrador irá conferir o PIX de R$ 50,00 em r.tobias@hotmail.com.br e liberar seus 30 dias de motorista."
    val req = FirestorePixRequest(
      id = "driver_${userId ?: "local"}",
      userId = userId ?: "local",
      email = normalizedEmail.ifBlank { _uiState.value.rider.email },
      userName = _uiState.value.rider.name.ifBlank { _uiState.value.currentUserName },
      phone = cleanPhone,
      requestType = "driver",
      amountBrl = 50.0,
      pixKey = "r.tobias@hotmail.com.br",
      status = "pending",
    )
    _uiState.update {
      it.copy(
        driverPixRequestNotice = notice,
        rideStatusNotice = notice,
        myPixRequests = listOf(req) + it.myPixRequests.filterNot { existing -> existing.requestType == "driver" },
      )
    }
    if (_uiState.value.isSuperAdmin || repository == null) {
      purchaseDriverPlan()
      return
    }
    val uid = userId
    if (repository != null && uid != null) {
      viewModelScope.launch {
        try {
          repository.submitPixRequest(req)
          repository.saveUserProfile(
            uid = uid,
            displayName = _uiState.value.rider.name,
            phone = cleanPhone,
            role = "passenger_pending_pix",
            linkedDriverId = _uiState.value.linkedDriver?.driverId.orEmpty(),
          )
        } catch (_: Exception) {}
      }
    }
  }

  fun purchaseCommercePlan() {
    hasExplicitRoleSelection = true
    val expiresAt = System.currentTimeMillis() + 30L * 24 * 3600 * 1000L
    DriverPreferences.setCommercePlanExpiresAt(getApplication(), expiresAt)
    val hasProfile = _uiState.value.myCommerceProfile != null
    _uiState.update { state ->
      state.copy(
        isAuthorizedCommerce = true,
        userRole = UserRole.CommerceAdmin,
        commerceTab = if (hasProfile) CommerceTab.Orders else CommerceTab.Profile,
        activeModal = ActiveSheetModal.None,
        commerceNotice = "✓ Plano Lojista (30 dias) liberado! Preencha e salve sua loja para aparecer aos clientes.",
      )
    }
    DriverPreferences.saveAppMode(getApplication(), "commerce")
    val uid = userId
    if (repository != null && uid != null) {
      viewModelScope.launch {
        try {
          repository.saveUserProfile(
            uid = uid,
            displayName = _uiState.value.rider.name,
            phone = _uiState.value.rider.phone,
            role = "commerce",
            linkedDriverId = _uiState.value.linkedDriver?.driverId.orEmpty(),
          )
        } catch (_: Exception) {}
      }
    }
  }

  fun requestCommerceActivationViaPix(
    phone: String = "",
    storeName: String = "",
    storeCategory: String = "food",
  ) {
    val cleanPhone = phone.filter { it.isDigit() }.ifBlank { _uiState.value.rider.phone.filter { it.isDigit() } }
    if (cleanPhone.length < 10) {
      _uiState.update {
        it.copy(commercePixRequestNotice = "Obrigatório informar o telefone/WhatsApp com DDD (mín. 10 dígitos) antes de solicitar.")
      }
      return
    }
    DriverPreferences.setClientPhone(getApplication(), cleanPhone)
    _uiState.update { state ->
      state.copy(rider = state.rider.copy(phone = state.rider.phone.ifBlank { cleanPhone }))
    }
    val notice = "✓ Solicitação enviada! O administrador irá conferir o PIX de R$ 50,00 em r.tobias@hotmail.com.br e liberar seu painel de Lojista."
    val req = FirestorePixRequest(
      id = "commerce_${userId ?: "local"}",
      userId = userId ?: "local",
      email = normalizedEmail.ifBlank { _uiState.value.rider.email },
      userName = _uiState.value.rider.name.ifBlank { _uiState.value.currentUserName },
      phone = cleanPhone,
      requestType = "commerce",
      storeName = storeName.trim(),
      storeCategory = storeCategory,
      amountBrl = 50.0,
      pixKey = "r.tobias@hotmail.com.br",
      status = "pending",
    )
    _uiState.update {
      it.copy(
        commercePixRequestNotice = notice,
        commerceNotice = notice,
        myPixRequests = listOf(req) + it.myPixRequests.filterNot { existing -> existing.requestType == "commerce" },
      )
    }
    if (_uiState.value.isSuperAdmin || repository == null) {
      purchaseCommercePlan()
      return
    }
    val uid = userId
    if (repository != null && uid != null) {
      viewModelScope.launch {
        try {
          repository.submitPixRequest(req)
          repository.saveUserProfile(
            uid = uid,
            displayName = _uiState.value.rider.name,
            phone = cleanPhone,
            role = "commerce_pending_pix",
            linkedDriverId = _uiState.value.linkedDriver?.driverId.orEmpty(),
          )
        } catch (_: Exception) {}
      }
    }
  }

  fun saveClientPhoneRegistration(name: String, phone: String): Boolean {
    val cleanPhone = phone.filter { it.isDigit() }.take(15)
    if (cleanPhone.length < 10) {
      _uiState.update {
        it.copy(clientPhoneNotice = "Cadastro obrigatório: informe seu telefone/WhatsApp com DDD (mín. 10 dígitos, ex: 41999990000).")
      }
      return false
    }
    val cleanName = name.trim().ifBlank { _uiState.value.rider.name }.ifBlank { "Cliente" }
    DriverPreferences.setClientPhone(getApplication(), cleanPhone)
    _uiState.update { state ->
      state.copy(
        rider = state.rider.copy(name = cleanName, phone = cleanPhone),
        clientPhoneNotice = null,
        firebaseSyncError = null,
        commerceNotice = null,
        driverJoinError = null,
        activeModal = if (state.activeModal == ActiveSheetModal.EditClientPhone) ActiveSheetModal.None else state.activeModal,
      )
    }
    val uid = userId
    if (repository != null && uid != null) {
      viewModelScope.launch {
        repository.saveUserProfile(
          uid = uid,
          displayName = cleanName,
          phone = cleanPhone,
          role = when (_uiState.value.userRole) {
            UserRole.DriverAdmin -> "driver"
            UserRole.CommerceAdmin -> "commerce"
            UserRole.SuperAdmin, UserRole.Client -> "passenger"
          },
          linkedDriverId = _uiState.value.linkedDriver?.driverId.orEmpty(),
        )
      }
    }
    return true
  }

  fun updateRiderProfile(name: String, email: String, phone: String) {
    val cleanPhone = phone.filter { it.isDigit() }.take(15)
    if (cleanPhone.length < 10) {
      _uiState.update {
        it.copy(clientPhoneNotice = "Cadastro obrigatório: informe seu telefone/WhatsApp com DDD (mín. 10 dígitos).")
      }
      return
    }
    DriverPreferences.setClientPhone(getApplication(), cleanPhone)
    _uiState.update { state ->
      state.copy(
        rider = state.rider.copy(name = name.trim().ifBlank { state.rider.name }, email = email, phone = cleanPhone),
        clientPhoneNotice = null,
      )
    }
    val uid = userId
    if (repository != null && uid != null) {
      viewModelScope.launch {
        repository.saveUserProfile(
          uid = uid,
          displayName = name.trim().ifBlank { _uiState.value.rider.name },
          phone = cleanPhone,
          role = when (_uiState.value.userRole) {
            UserRole.DriverAdmin -> "driver"
            UserRole.CommerceAdmin -> "commerce"
            UserRole.SuperAdmin, UserRole.Client -> "passenger"
          },
          linkedDriverId = _uiState.value.linkedDriver?.driverId.orEmpty(),
        )
      }
    }
  }

  fun updateDriverProfile(
    name: String,
    phone: String,
    vehicle: String,
    plate: String,
    color: String = "Branco",
    pricePerKm: Double = _uiState.value.myDriverProfile?.pricePerKm ?: DriverPreferences.getDriverPricePerKm(getApplication()),
    apkDownloadUrl: String = _uiState.value.apkDownloadUrl,
  ) {
    if (!_uiState.value.isAuthorizedDriver) {
      _uiState.update {
        it.copy(firebaseSyncError = "Conta não autorizada como motorista.")
      }
      return
    }
    val cleanPhone = phone.filter { it.isDigit() }
    if (cleanPhone.length < 10) {
      _uiState.update {
        it.copy(firebaseSyncError = "Cadastro obrigatório: informe seu telefone/WhatsApp com DDD (mín. 10 dígitos).")
      }
      return
    }
    val cleanName = name.trim().ifBlank { "Motorista" }
    val cleanVehicle = vehicle.trim().ifBlank { "Carro" }
    val cleanPlate = plate.trim().uppercase().ifBlank { "---" }
    val cleanColor = color.trim().ifBlank { "Branco" }
    val safeRate = pricePerKm.coerceIn(0.5, 50.0)
    val cleanApkUrl = apkDownloadUrl.trim().take(400)

    DriverPreferences.saveDriver(getApplication(), cleanName, cleanPhone, cleanVehicle, cleanPlate, cleanColor, safeRate, cleanApkUrl)
    if (_uiState.value.rider.phone.filter { it.isDigit() }.length < 10) {
      DriverPreferences.setClientPhone(getApplication(), cleanPhone)
    }
    val updatedDriver = DriverPreferences.getDriverInfo(getApplication(), userId ?: "local_driver")
    _uiState.update { state ->
      val updatedProducts = state.products.map { prod ->
        prod.copy(
          driver = updatedDriver,
          blurb = "${updatedDriver.vehicleModel} · R$ ${String.format(java.util.Locale("pt", "BR"), "%.2f", safeRate)}/km",
        )
      }
      state.copy(
        rider = state.rider.copy(phone = state.rider.phone.ifBlank { cleanPhone }),
        driverWhatsAppNumber = cleanPhone,
        apkDownloadUrl = cleanApkUrl,
        drivers = listOf(updatedDriver),
        products = updatedProducts,
        firebaseSyncError = null,
      )
    }

    val uid = userId
    if (repository != null && uid != null) {
      val coord = _uiState.value.userCurrentCoordinate
      viewModelScope.launch {
        _uiState.update { it.copy(isSavingDriverProfile = true, firebaseSyncError = null) }
        repository.saveDriverProfile(
          driverId = uid,
          email = normalizedEmail,
          name = cleanName,
          phone = cleanPhone,
          vehicleModel = cleanVehicle,
          vehicleColor = cleanColor,
          plate = cleanPlate,
          pricePerKm = safeRate,
          apkDownloadUrl = cleanApkUrl,
          lat = coord.lat,
          lon = coord.lon,
        ).onSuccess { drv ->
          _uiState.update { it.copy(myDriverProfile = drv, apkDownloadUrl = drv.apkDownloadUrl, isSavingDriverProfile = false) }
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
    RideAlertNotifier.stopAlert(getApplication())
    if (_uiState.value.incomingRidePopup?.id == ride.id) {
      _uiState.update { it.copy(incomingRidePopup = null) }
    }
    val rideId = ride.id.trim()
    val repo = repository
    if (repo == null) {
      _uiState.update { state ->
        state.copy(
          liveDriverRides = state.liveDriverRides.map { if (it.id == ride.id) it.copy(status = newStatus) else it },
          rideStatusNotice = if (newStatus == "cancelled") "Corrida cancelada." else state.rideStatusNotice,
          firebaseSyncError = null,
        )
      }
      return
    }
    if (rideId.isEmpty()) {
      _uiState.update { it.copy(firebaseSyncError = "Erro: ID da corrida inválido.") }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(busyRideId = rideId, firebaseSyncError = null) }
      repo.updateRideStatus(rideId, newStatus)
        .onSuccess {
          _uiState.update { state ->
            state.copy(
              busyRideId = null,
              liveDriverRides = state.liveDriverRides.map { if (it.id == rideId) it.copy(status = newStatus) else it },
              rideStatusNotice = if (newStatus == "cancelled") "Corrida cancelada." else null,
              firebaseSyncError = null,
            )
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              busyRideId = null,
              firebaseSyncError = "Erro ao atualizar corrida: ${err.localizedMessage ?: "tente novamente."}",
            )
          }
        }
    }
  }

  fun cancelRideAsDriver(ride: FirestoreRide) {
    advanceRideAsDriver(ride, "cancelled")
  }

  fun cancelRideAsPassenger() {
    cancelJobs()
    val rideId = _uiState.value.activeRideId?.trim()
    _uiState.update {
      it.copy(
        ridePhase = RidePhase.None,
        activeRideId = null,
        activeRideStatus = null,
        driverArrived = false,
        approachProgress = 0f,
        tripProgress = 0f,
        rideStatusNotice = "Corrida cancelada.",
        firebaseSyncError = null,
        activeModal = ActiveSheetModal.None,
      )
    }
    val repo = repository ?: return
    if (!rideId.isNullOrEmpty()) {
      viewModelScope.launch {
        repo.updateRideStatus(rideId, "cancelled").onFailure { err ->
          _uiState.update { it.copy(firebaseSyncError = "Erro ao cancelar corrida: ${err.localizedMessage}") }
        }
      }
    }
  }

  fun clearFirebaseError() {
    _uiState.update { it.copy(firebaseSyncError = null, rideStatusNotice = null) }
  }

  fun setAppForeground(inForeground: Boolean) {
    isAppInForeground = inForeground
    RideAlertNotifier.isAppForeground = inForeground
  }

  fun selectDriverTab(tab: DriverTab) {
    _uiState.update { it.copy(driverTab = tab) }
  }

  fun toggleHideDriverEarnings() {
    val next = !_uiState.value.hideDriverEarnings
    DriverPreferences.setDriverEarningsHidden(getApplication(), next)
    _uiState.update { it.copy(hideDriverEarnings = next) }
  }

  fun toggleDriverOnline() {
    _uiState.update { state ->
      val next = !state.isDriverOnline
      if (!next) {
        RideAlertNotifier.stopAlert(getApplication())
      }
      state.copy(
        isDriverOnline = next,
        incomingRidePopup = if (next) state.incomingRidePopup else null,
      )
    }
    syncDriverOnlineService()
  }

  fun dismissIncomingRidePopup() {
    RideAlertNotifier.stopAlert(getApplication())
    _uiState.update { it.copy(incomingRidePopup = null) }
  }

  fun reopenPendingRidePopup(ride: FirestoreRide) {
    _uiState.update { it.copy(incomingRidePopup = ride) }
  }

  fun acceptIncomingRide(ride: FirestoreRide) {
    advanceRideAsDriver(ride, "accepted")
  }

  fun declineIncomingRide(ride: FirestoreRide) {
    advanceRideAsDriver(ride, "cancelled")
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
      val bias = _uiState.value.userCurrentCoordinate
      val results = LocationService.searchAddresses(q, biasCoord = bias)
      _uiState.update { it.copy(apiSearchResults = results, isSearchingPublicApi = false) }
    }
  }

  fun openWhereTo(initialQuery: String = "") {
    if (repository != null && !_uiState.value.hasValidClientPhone) {
      _uiState.update {
        it.copy(
          clientPhoneNotice = "Cadastro obrigatório: informe seu telefone/WhatsApp com DDD antes de chamar uma corrida.",
          activeModal = ActiveSheetModal.EditClientPhone,
        )
      }
      return
    }
    if (repository != null && !_uiState.value.hasAcceptedFriend) {
      _uiState.update {
        it.copy(
          rideStatusNotice = "Adicione e aguarde o aceite de 1 motorista amigo antes de pedir uma corrida.",
          activeModal = ActiveSheetModal.ManageFriends,
        )
      }
      return
    }
    cancelJobs()
    _uiState.update {
      it.copy(
        ridePhase = RidePhase.WhereTo,
        searchQuery = initialQuery,
        apiSearchResults = emptyList(),
        isSearchingPublicApi = false,
        isEditingPickup = false,
        pickupSearchQuery = "",
        pickupSearchResults = emptyList(),
        isSearchingPickupApi = false,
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
    if (repository != null && !_uiState.value.hasValidClientPhone) {
      _uiState.update {
        it.copy(
          clientPhoneNotice = "Cadastro obrigatório: informe seu telefone/WhatsApp com DDD antes de chamar uma corrida.",
          activeModal = ActiveSheetModal.EditClientPhone,
        )
      }
      return
    }
    if (repository != null && !_uiState.value.hasAcceptedFriend) {
      _uiState.update {
        it.copy(
          rideStatusNotice = "Adicione e aguarde o aceite de 1 motorista amigo antes de pedir uma corrida.",
          activeModal = ActiveSheetModal.ManageFriends,
        )
      }
      return
    }
    cancelJobs()
    val origin = _uiState.value.userCurrentCoordinate
    val route = Routes.routeForDestination(place.id, place.coordinate, origin)
    val ratePerKm = _uiState.value.linkedDriver?.pricePerKm ?: _uiState.value.selectedProduct.driver.pricePerKm
    val estimatedBrl = Routes.estimateFareBrl(origin, place.coordinate, ratePerKm)
    val recentPlace = place.copy(isRecent = true)
    _uiState.update { state ->
      val existing = state.places.toMutableList()
      val idx = existing.indexOfFirst { it.id == recentPlace.id }
      if (idx >= 0) {
        existing[idx] = recentPlace
      } else {
        existing.add(0, recentPlace)
      }
      state.copy(
        selectedDestination = recentPlace,
        places = existing,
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
    val repo = repository
    val uid = userId

    if (repo == null) {
      _uiState.update {
        it.copy(
          ridePhase = RidePhase.FindingRide,
          approachProgress = 0f,
          driverArrived = false,
          tripProgress = 0f,
          firebaseSyncError = null,
        )
      }
      flowJob = viewModelScope.launch {
        delay(DemoScript.NORMAL_FINDING_DURATION_MS)
        startDriverArriving(durationMs = DemoScript.NORMAL_APPROACH_DURATION_MS, arriveAtEnd = true)
      }
      return
    }

    if (state.rider.phone.filter { it.isDigit() }.length < 10) {
      _uiState.update {
        it.copy(
          firebaseSyncError = "Cadastro obrigatório: informe seu telefone/WhatsApp com DDD antes de chamar um motorista.",
          clientPhoneNotice = "Informe seu WhatsApp com DDD para que o motorista possa falar com você.",
          activeModal = ActiveSheetModal.EditClientPhone,
        )
      }
      return
    }

    val acceptedDriverId = state.acceptedDriverFriends
      .firstOrNull { it.driverId == state.linkedDriver?.driverId }?.driverId
      ?: state.acceptedDriverFriends.firstOrNull()?.driverId

    val targetDriver = state.linkedDriver?.takeIf { it.driverId == acceptedDriverId }

    if (uid == null || targetDriver == null || acceptedDriverId == null) {
      _uiState.update {
        it.copy(
          ridePhase = RidePhase.None,
          firebaseSyncError = "Você só pode chamar corridas para um motorista amigo aceito.",
          activeModal = ActiveSheetModal.ManageFriends,
        )
      }
      return
    }

    _uiState.update {
      it.copy(
        ridePhase = RidePhase.FindingRide,
        approachProgress = 0f,
        driverArrived = false,
        tripProgress = 0f,
        firebaseSyncError = null,
      )
    }

    val dest = state.selectedDestination
    val coordsLabel = LocationService.formatCoordinates(state.userCurrentCoordinate.lat, state.userCurrentCoordinate.lon)
    val originDisplay = state.userCurrentLocationName
      .takeIf { it.isNotBlank() && !it.startsWith("Obtendo") && !it.startsWith("GPS indisponível") }
      ?: "GPS: $coordsLabel"
    val ride = FirestoreRide(
      passengerId = uid,
      passengerName = state.rider.name.ifBlank { "Cliente" },
      passengerPhone = state.rider.phone,
      driverId = targetDriver.driverId,
      driverName = targetDriver.name,
      vehicleLabel = "${targetDriver.vehicleModel} · ${targetDriver.plate}",
      originName = originDisplay,
      originLat = state.userCurrentCoordinate.lat,
      originLon = state.userCurrentCoordinate.lon,
      destinationName = dest?.name ?: "Matinhos",
      destinationAddress = dest?.address ?: "Matinhos - PR",
      destLat = dest?.coordinate?.lat ?: Routes.doloresPickup.lat,
      destLon = dest?.coordinate?.lon ?: Routes.doloresPickup.lon,
      priceBrl = state.selectedProduct.priceUsd,
      paymentMethod = state.paymentMethodLabel,
      seatOption = state.seatOptionLabel,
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

  fun setSeatOption(seats: Int, preference: String) {
    _uiState.update {
      it.copy(
        selectedSeats = seats.coerceIn(1, 4),
        seatPreference = preference.ifBlank { "Indiferente" },
        activeModal = ActiveSheetModal.None,
      )
    }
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
    if (!_uiState.value.isSuperAdmin) return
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
  pricePerKm = pricePerKm.coerceIn(0.5, 50.0),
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
