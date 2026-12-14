package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.Routes
import com.example.model.DriverTab
import com.example.model.MainTab
import com.example.model.RidePhase
import com.example.model.UserRole
import android.app.Application
import com.example.viewmodel.UberViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Mytinhos", appName)
  }

  @Test
  fun `ride flow transitions from home to rate and back`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = UberViewModel(app)
    assertEquals(MainTab.Home, vm.uiState.value.activeTab)
    assertEquals(RidePhase.None, vm.uiState.value.ridePhase)

    vm.openWhereTo()
    assertEquals(RidePhase.WhereTo, vm.uiState.value.ridePhase)

    val destination = vm.uiState.value.places.first { it.id == "caioba" }
    vm.selectDestination(destination)
    assertEquals(RidePhase.ChooseRide, vm.uiState.value.ridePhase)
    assertEquals("ubertinho_kwid", vm.uiState.value.selectedProductId)

    vm.setSeatOption(3, "Banco traseiro")
    assertEquals(3, vm.uiState.value.selectedSeats)
    assertEquals("3 lugares · Banco traseiro", vm.uiState.value.seatOptionLabel)

    vm.proceedToConfirmPickup()
    assertEquals(RidePhase.ConfirmPickup, vm.uiState.value.ridePhase)

    vm.startOnTrip()
    assertEquals(RidePhase.OnTrip, vm.uiState.value.ridePhase)

    vm.completeTripToRate()
    assertEquals(RidePhase.RateTrip, vm.uiState.value.ridePhase)

    vm.setStarRating(5)
    vm.selectTipPreset(3)
    vm.submitRating()
    assertEquals(RidePhase.None, vm.uiState.value.ridePhase)
    assertEquals(MainTab.Home, vm.uiState.value.activeTab)
  }

  @Test
  fun `driver map tab and online toggle update state cleanly`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = UberViewModel(app, initialPreLoginRole = "driver")
    assertEquals(DriverTab.MapHome, vm.uiState.value.driverTab)
    assertTrue(vm.uiState.value.isDriverOnline)

    vm.toggleDriverOnline()
    assertFalse(vm.uiState.value.isDriverOnline)

    vm.selectDriverTab(DriverTab.Settings)
    assertEquals(DriverTab.Settings, vm.uiState.value.driverTab)
  }

  @Test
  fun `smooth angle step never exceeds 15 degrees`() {
    val next = Routes.smoothAngleStep(currentDeg = 175f, targetDeg = -170f, maxDeltaDeg = 15f)
    assertEquals(190f, next, 0.01f)
    val clamped = Routes.smoothAngleStep(currentDeg = 0f, targetDeg = 90f, maxDeltaDeg = 15f)
    assertTrue(clamped <= 15.01f)
  }

  @Test
  fun `default user is client and only super admin is pre-authorized without firestore`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val clientVm = UberViewModel(app, userEmail = "cliente@gmail.com")
    assertFalse(clientVm.uiState.value.isSuperAdmin)
    assertFalse(clientVm.uiState.value.isAuthorizedDriver)
    assertEquals(com.example.model.UserRole.Client, clientVm.uiState.value.userRole)

    clientVm.chooseDriverMode()
    assertEquals(com.example.model.UserRole.Client, clientVm.uiState.value.userRole)

    val adminVm = UberViewModel(app, userEmail = "sb4fun88@gmail.com")
    assertTrue(adminVm.uiState.value.isSuperAdmin)
    assertTrue(adminVm.uiState.value.isAuthorizedDriver)
    adminVm.chooseDriverMode()
    assertEquals(com.example.model.UserRole.DriverAdmin, adminVm.uiState.value.userRole)
  }

  @Test
  fun `qr code payload extractor parses mytinhos and ubertinho driver links`() {
    assertEquals("UB9X4K", com.example.components.extractCodeFromQrPayload("mytinhos://driver/ub9x4k"))
    assertEquals("UB9X4K", com.example.components.extractCodeFromQrPayload("ubertinho://driver/ub9x4k"))
    assertEquals("UB9X4K", com.example.components.extractCodeFromQrPayload("  ub9x4k  "))
  }

  @Test
  fun `custom pricePerKm calculates proportional fare and saves driver settings`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = UberViewModel(app, userEmail = "sb4fun88@gmail.com")
    vm.chooseDriverMode()
    vm.updateDriverProfile(
      name = "Carlos",
      phone = "5541999990001",
      vehicle = "Onix",
      plate = "ABC1D23",
      color = "Prata",
      pricePerKm = 5.0,
      apkDownloadUrl = "https://example.com/app.apk",
    )
    assertEquals(5.0, vm.uiState.value.selectedProduct.driver.pricePerKm, 0.01)
    assertEquals("https://example.com/app.apk", vm.uiState.value.apkDownloadUrl)

    val cheap = Routes.estimateFareBrl(Routes.doloresPickup, com.example.model.LatLng(-25.8175, -48.5428), pricePerKm = 2.0)
    val pricey = Routes.estimateFareBrl(Routes.doloresPickup, com.example.model.LatLng(-25.8175, -48.5428), pricePerKm = 6.0)
    assertTrue(pricey > cheap)
  }

  @Test
  fun `passenger can cancel active ride cleanly`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = UberViewModel(app)
    val destination = vm.uiState.value.places.first()
    vm.selectDestination(destination)
    vm.proceedToConfirmPickup()
    vm.startOnTrip()
    assertEquals(RidePhase.OnTrip, vm.uiState.value.ridePhase)

    vm.cancelRideAsPassenger()
    assertEquals(RidePhase.None, vm.uiState.value.ridePhase)
    assertEquals("Corrida cancelada.", vm.uiState.value.rideStatusNotice)
  }

  @Test
  fun `app updater parses git slugs and detects newer builds accurately`() {
    assertEquals("sb4fun88/ubertinho", com.example.data.AppUpdater.parseGitRepoSlug("https://github.com/sb4fun88/ubertinho"))
    assertEquals("sb4fun88/ubertinho", com.example.data.AppUpdater.parseGitRepoSlug("sb4fun88/ubertinho"))
    assertEquals(3, com.example.data.AppUpdater.extractBuildCodeFromTag("build-3"))

    assertTrue(
      com.example.data.AppUpdater.isRemoteVersionNewer(
        localVersionCode = 1,
        localVersionName = "1.0",
        remoteVersionCode = 2,
        remoteVersionName = "1.0",
      ),
    )
    assertTrue(
      com.example.data.AppUpdater.isRemoteVersionNewer(
        localVersionCode = 1,
        localVersionName = "1.0",
        remoteVersionCode = 1,
        remoteVersionName = "v1.1",
      ),
    )
    assertFalse(
      com.example.data.AppUpdater.isRemoteVersionNewer(
        localVersionCode = 2,
        localVersionName = "1.2",
        remoteVersionCode = 2,
        remoteVersionName = "1.2",
      ),
    )
  }

  @Test
  fun `app updater preconfigures rtobiaszd Driver repo and publishNextAppRelease works for super admin`() {
    assertEquals("rtobiaszd/Driver", com.example.data.AppUpdater.DEFAULT_GIT_REPO)
    assertEquals("https://raw.githubusercontent.com/rtobiaszd/Driver/main/ubertinho-motorista-cliente.apk", com.example.data.AppUpdater.DEFAULT_APK_RAW_URL)

    val app = ApplicationProvider.getApplicationContext<Application>()
    val adminVm = UberViewModel(app, userEmail = "sb4fun88@gmail.com")
    assertTrue(adminVm.uiState.value.isSuperAdmin)

    adminVm.publishNextAppRelease()
    val release = adminVm.uiState.value.appReleaseConfig
    assertNotNull(release)
    assertEquals("rtobiaszd/Driver", release?.gitRepo)
    assertEquals("https://raw.githubusercontent.com/rtobiaszd/Driver/main/ubertinho-motorista-cliente.apk", release?.apkUrl)
    assertTrue((release?.versionCode ?: 0) >= 2)
    assertFalse(release?.autoUpdateEnabled ?: true)
    val notice = adminVm.uiState.value.updateStatusNotice.orEmpty()
    assertTrue(notice.contains("v"))
    assertFalse(notice.contains("github", ignoreCase = true))
  }

  @Test
  fun `ride alert notifier stays active until stopped`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val fakeRide = com.example.firebase.FirestoreRide(
      id = "ride_alert_1",
      passengerName = "Maria",
      originName = "Praia Brava",
      destinationName = "Centro",
      priceBrl = 18.0,
    )
    com.example.data.RideAlertNotifier.startContinuousRideAlert(context, fakeRide, inForeground = true)
    assertTrue(com.example.data.RideAlertNotifier.isAlertActive)
    assertEquals("ride_alert_1", com.example.data.RideAlertNotifier.activeAlertRideId)

    com.example.data.RideAlertNotifier.stopAlert(context)
    assertFalse(com.example.data.RideAlertNotifier.isAlertActive)
  }

  @Test
  fun `reverse geocode keeps exact coordinates when house number is missing`() {
    val withNumber = com.example.data.LocationService.buildReverseGeocodeResult(
      road = "Av. Atlântica",
      house = "450",
      suburb = "Caiobá",
      city = "Matinhos",
      fallbackDisplay = "",
      coords = "-25.825000, -48.531000",
    )
    assertTrue(withNumber.hasHouseNumber)
    assertEquals("Av. Atlântica, 450 · Caiobá - Matinhos", withNumber.displayAddress)

    val withoutNumber = com.example.data.LocationService.buildReverseGeocodeResult(
      road = "Av. Atlântica",
      house = "",
      suburb = "Caiobá",
      city = "Matinhos",
      fallbackDisplay = "",
      coords = "-25.825123, -48.531456",
    )
    assertFalse(withoutNumber.hasHouseNumber)
    assertTrue(withoutNumber.displayAddress.contains("sem nº"))
    assertTrue(withoutNumber.displayAddress.contains("-25.825123, -48.531456"))
  }

  @Test
  fun `selecting custom pickup recalculates active route origin coordinates`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = UberViewModel(app)
    val destination = vm.uiState.value.places.first { it.id == "caioba" }
    vm.selectDestination(destination)

    val customCoord = com.example.model.LatLng(-25.812345, -48.549876)
    val customPickup = com.example.model.Place(
      id = "custom_pickup",
      name = "Rua Paraná, 120",
      address = "Rua Paraná, 120, Centro, Matinhos",
      coordinate = customCoord,
      isRecent = false,
      category = "Endereço",
      defaultTripMinutes = 12,
    )
    vm.selectPickupPlace(customPickup)

    assertEquals(customCoord, vm.uiState.value.userCurrentCoordinate)
    assertEquals("Rua Paraná, 120", vm.uiState.value.userCurrentLocationName)
    assertEquals("-25.812345, -48.549876", vm.uiState.value.userCurrentCoordsLabel)
    assertEquals(customCoord, vm.uiState.value.activeRoutePoints.first())
  }

  @Test
  fun `osm tile mercator math computes expected tile indices and zoom`() {
    val lat = -25.8200
    val lon = -48.5380
    val tx = com.example.data.OsmTileCache.lonToTileX(lon, 15)
    val ty = com.example.data.OsmTileCache.latToTileY(lat, 15)
    assertEquals(11965, com.example.data.OsmTileCache.floorTile(tx))
    assertTrue(com.example.data.OsmTileCache.floorTile(ty) in 18800..18900)
    assertEquals(lon, com.example.data.OsmTileCache.tileXToLon(tx, 15), 1e-4)
    assertEquals(lat, com.example.data.OsmTileCache.tileYToLat(ty, 15), 1e-4)
    val zoom = com.example.data.OsmTileCache.computeBestZoom(
      minLat = -25.825,
      maxLat = -25.815,
      minLon = -48.545,
      maxLon = -48.530,
      areaWidthPx = 900f,
      areaHeightPx = 900f,
      tileSizePx = 512f,
    )
    assertTrue(zoom in 10..17)
  }

  @Test
  fun `driver earnings hide toggle and super admin restriction work as expected`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = UberViewModel(app, userEmail = "outro@gmail.com", initialPreLoginRole = "driver")
    assertFalse(vm.uiState.value.isSuperAdmin)
    assertFalse(vm.uiState.value.hideDriverEarnings)

    vm.toggleHideDriverEarnings()
    assertTrue(vm.uiState.value.hideDriverEarnings)
    vm.toggleHideDriverEarnings()
    assertFalse(vm.uiState.value.hideDriverEarnings)

    vm.selectDriverTab(DriverTab.Rides)
    assertEquals(DriverTab.Rides, vm.uiState.value.driverTab)
    vm.selectDriverTab(DriverTab.Clients)
    assertEquals(DriverTab.Clients, vm.uiState.value.driverTab)

    vm.authorizeDriverByAdmin("novo@gmail.com", "5541999990000")
    assertEquals("Apenas o administrador principal pode autorizar motoristas.", vm.uiState.value.adminAuthNotice)
  }

  @Test
  fun `client nearby drivers tab and driver plan purchase work as expected`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = UberViewModel(app, userEmail = "cliente@gmail.com", initialPreLoginRole = "client")
    assertEquals(UserRole.Client, vm.uiState.value.userRole)

    vm.selectTab(MainTab.NearbyDrivers)
    assertEquals(MainTab.NearbyDrivers, vm.uiState.value.activeTab)

    vm.requestDriverActivationViaPix("5541988887777")
    assertTrue(vm.uiState.value.driverPixRequestNotice?.contains("r.tobias@hotmail.com.br") == true)

    val adminVm = UberViewModel(app, userEmail = "sb4fun88@gmail.com")
    assertTrue(adminVm.uiState.value.isSuperAdmin)
    adminVm.authorizeDriverByAdmin("motorista@gmail.com", "5541999991234")
    assertEquals("✓ PIX confirmado! Motorista motorista@gmail.com liberado por 30 dias com sucesso.", adminVm.uiState.value.adminAuthNotice)
    assertTrue(adminVm.uiState.value.authorizedDriversList.any { it.email == "motorista@gmail.com" })

    vm.purchaseDriverPlan()
    assertTrue(vm.uiState.value.isAuthorizedDriver)
    assertEquals(UserRole.DriverAdmin, vm.uiState.value.userRole)
  }

  @Test
  fun `commerce hub supports lojista R$50 PIX plan gating, food, drinks, stores, hotels, and reservations`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val merchantVm = UberViewModel(app, userId = "shop_caioba", userEmail = "pousada@matinhos.com")
    val adminVm = UberViewModel(app, userEmail = "sb4fun88@gmail.com")

    // Without authorization, opening commerce entry triggers R$ 50 PIX checkout
    merchantVm.openCommerceEntry()
    assertEquals(com.example.model.ActiveSheetModal.BecomeCommerceCheckout, merchantVm.uiState.value.activeModal)
    merchantVm.requestCommerceActivationViaPix("41999990001")
    assertTrue(merchantVm.uiState.value.commercePixRequestNotice?.contains("r.tobias@hotmail.com.br") == true)

    // Non-admin cannot authorize commerces
    merchantVm.authorizeCommerceByAdmin("outra@matinhos.com", "41999990002")
    assertEquals("Apenas o administrador principal pode autorizar lojistas.", merchantVm.uiState.value.adminCommerceAuthNotice)

    // Super admin verifies PIX and authorizes lojista for 30 days
    adminVm.authorizeCommerceByAdmin("pousada@matinhos.com", "41999990001")
    assertTrue(adminVm.uiState.value.authorizedCommercesList.any { it.email == "pousada@matinhos.com" })

    // Merchant activates 30-day plan and lands directly in Store Admin Profile setup
    merchantVm.purchaseCommercePlan()
    assertTrue(merchantVm.uiState.value.isAuthorizedCommerce)
    assertEquals(UserRole.CommerceAdmin, merchantVm.uiState.value.userRole)
    assertEquals(com.example.model.CommerceTab.Profile, merchantVm.uiState.value.commerceTab)
    assertEquals(com.example.model.ActiveSheetModal.None, merchantVm.uiState.value.activeModal)

    merchantVm.saveCommerceProfile(
      name = "Lanchonete & Bebidas Sol",
      category = "drinks",
      description = "Bebidas geladas e lanches na orla",
      neighborhood = "Caiobá",
      address = "Av. Atlântica, 800",
      phone = "41999990001",
      pixKey = "pousada@matinhos.com",
      deliveryFeeBrl = 5.0,
      etaMinutes = 25,
      isActive = true,
    )
    assertEquals(UserRole.CommerceAdmin, merchantVm.uiState.value.userRole)
    assertNotNull(merchantVm.uiState.value.myCommerceProfile)
    assertTrue(merchantVm.uiState.value.commerces.any { it.name == "Lanchonete & Bebidas Sol" })

    merchantVm.addCommerceItem("Água de Coco 500ml", "Gelada na hora", 12.0, "drink")
    assertEquals(1, merchantVm.uiState.value.myCommerceItems.size)
    val itemId = merchantVm.uiState.value.myCommerceItems.first().id

    merchantVm.toggleCommerceItemAvailability(itemId, false)
    assertFalse(merchantVm.uiState.value.myCommerceItems.first().isAvailable)
    merchantVm.toggleCommerceItemAvailability(itemId, true)
    assertTrue(merchantVm.uiState.value.myCommerceItems.first().isAvailable)

    val store = merchantVm.uiState.value.myCommerceProfile!!
    merchantVm.openCommerceDirectory(com.example.model.CommerceCategoryFilter.Drinks)
    assertEquals(UserRole.Client, merchantVm.uiState.value.userRole)
    assertEquals(MainTab.Services, merchantVm.uiState.value.activeTab)
    assertEquals(1, merchantVm.uiState.value.filteredCommerces.size)

    merchantVm.placeCommerceOrder(
      commerce = store,
      orderType = "delivery",
      itemsSummary = "2x Água de Coco 500ml",
      totalBrl = 29.0,
      deliveryAddress = "Rua da Matriz, 100",
    )
    assertEquals(MainTab.Activity, merchantVm.uiState.value.activeTab)
    assertEquals(1, merchantVm.uiState.value.liveCustomerOrders.size)
    assertFalse(merchantVm.uiState.value.liveCustomerOrders.first().needsDriverDelivery)
    val orderId = merchantVm.uiState.value.liveCustomerOrders.first().id

    merchantVm.updateCommerceOrderStatus(orderId, "confirmed")
    assertEquals("confirmed", merchantVm.uiState.value.liveCustomerOrders.first().status)

    val hotelStore = store.copy(category = "hotel", name = "Pousada Beira-Mar")
    merchantVm.placeCommerceOrder(
      commerce = hotelStore,
      orderType = "reservation",
      itemsSummary = "Suíte Casal (2 diária(s))",
      totalBrl = 420.0,
      deliveryAddress = "Av. Atlântica, 800",
      checkInDate = "20/12/2026",
      checkOutDate = "22/12/2026",
      guestsCount = 2,
    )
    assertEquals(2, merchantVm.uiState.value.liveCustomerOrders.size)
    assertEquals("reservation", merchantVm.uiState.value.liveCustomerOrders.first().orderType)
  }

  @Test
  fun `super admin role switching, immediate store publishing, and PIX request tracking work cleanly`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val adminVm = UberViewModel(app, userEmail = "sb4fun88@gmail.com")
    val clientVm = UberViewModel(app, userId = "client_pix_1", userEmail = "padaria@matinhos.com")

    // Client requests commerce PIX with optional store name
    clientVm.requestCommerceActivationViaPix(
      phone = "41999887766",
      storeName = "Padaria Caiobá",
      storeCategory = "food",
    )
    assertTrue(clientVm.uiState.value.myPendingCommercePix)

    // Super admin switches between SuperAdmin, CommerceAdmin, DriverAdmin, and Client cleanly
    adminVm.chooseSuperAdminMode()
    assertEquals(UserRole.SuperAdmin, adminVm.uiState.value.userRole)

    adminVm.selectAdminTab(com.example.model.AdminTab.Commerces)
    assertEquals(com.example.model.AdminTab.Commerces, adminVm.uiState.value.adminTab)

    // Authorize merchant WITH store name immediately publishes to client directory
    adminVm.authorizeCommerceByAdmin(
      email = "pousada@matinhos.com",
      phone = "41988889999",
      storeName = "Pousada Brisa do Mar",
      storeCategory = "hotel",
      storeNeighborhood = "Caiobá",
    )
    assertTrue(adminVm.uiState.value.authorizedCommercesList.any { it.email == "pousada@matinhos.com" })
    val published = adminVm.uiState.value.commerces.firstOrNull { it.name == "Pousada Brisa do Mar" }
    assertNotNull(published)
    assertTrue(published!!.isActive)

    adminVm.toggleCommerceActiveByAdmin(published, false)
    assertFalse(adminVm.uiState.value.commerces.first { it.id == published.id }.isActive)

    adminVm.deleteCommerceByAdmin(published)
    assertFalse(adminVm.uiState.value.commerces.any { it.id == published.id })

    // Super admin can enter CommerceAdmin directly without being snapped back
    adminVm.openCommerceEntry()
    assertEquals(UserRole.CommerceAdmin, adminVm.uiState.value.userRole)
    assertEquals(com.example.model.CommerceTab.Profile, adminVm.uiState.value.commerceTab)

    adminVm.setUserRole(UserRole.Client)
    assertEquals(UserRole.Client, adminVm.uiState.value.userRole)
  }

  @Test
  fun `mandatory phone registration is enforced for client, driver, and commerce roles`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    // Clear any saved prefs for clean test
    com.example.data.DriverPreferences.getPrefs(app).edit().clear().commit()

    // 1. Client phone registration
    val clientVm = UberViewModel(app, userId = "client_phone_test", userEmail = "cliente@matinhos.com")
    assertFalse(clientVm.uiState.value.hasValidClientPhone)
    assertFalse(clientVm.saveClientPhoneRegistration("João", "12345"))
    assertTrue(clientVm.uiState.value.clientPhoneNotice?.contains("obrigatório", ignoreCase = true) == true)

    val dummyStore = com.example.firebase.FirestoreCommerce(
      id = "store_1",
      commerceId = "store_1",
      name = "Lanchonete Caiobá",
      phone = "41999990000",
    )
    clientVm.placeCommerceOrder(
      commerce = dummyStore,
      orderType = "delivery",
      itemsSummary = "1x X-Salada",
      totalBrl = 25.0,
      deliveryAddress = "Av. Atlântica, 100",
    )
    assertEquals(com.example.model.ActiveSheetModal.EditClientPhone, clientVm.uiState.value.activeModal)
    assertTrue(clientVm.uiState.value.liveCustomerOrders.isEmpty())

    assertTrue(clientVm.saveClientPhoneRegistration("João", "(41) 99988-7766"))
    assertTrue(clientVm.uiState.value.hasValidClientPhone)
    assertEquals("41999887766", clientVm.uiState.value.rider.phone)

    // 2. Driver phone enforcement (PIX request + profile save + admin authorization)
    val pixCandidateVm = UberViewModel(app, userId = "driver_pix_test", userEmail = "drv@matinhos.com")
    pixCandidateVm.requestDriverActivationViaPix("123")
    assertTrue(pixCandidateVm.uiState.value.driverPixRequestNotice?.contains("Obrigatório") == true)
    assertFalse(pixCandidateVm.uiState.value.isAuthorizedDriver)

    val driverVm = UberViewModel(app, userId = "driver_phone_test", userEmail = "drv@matinhos.com", initialPreLoginRole = "driver")
    driverVm.updateDriverProfile(name = "Pedro", phone = "999", vehicle = "Gol", plate = "ABC1234")
    assertTrue(driverVm.uiState.value.firebaseSyncError?.contains("obrigatório", ignoreCase = true) == true)

    // 3. Lojista phone enforcement (PIX request + profile save + admin authorization)
    val shopVm = UberViewModel(app, userId = "shop_phone_test", userEmail = "loja@matinhos.com", initialPreLoginRole = "commerce")
    shopVm.requestCommerceActivationViaPix("1234", "Mercado Sol", "market")
    assertTrue(shopVm.uiState.value.commercePixRequestNotice?.contains("Obrigatório") == true)

    shopVm.saveCommerceProfile(
      name = "Mercado Sol",
      category = "market",
      description = "Mercearia",
      neighborhood = "Caiobá",
      address = "Rua A, 10",
      phone = "123",
      pixKey = "loja@matinhos.com",
      deliveryFeeBrl = 5.0,
      etaMinutes = 25,
      isActive = true,
    )
    assertTrue(shopVm.uiState.value.commerceNotice?.contains("obrigatório", ignoreCase = true) == true)

    val adminVm = UberViewModel(app, userEmail = "sb4fun88@gmail.com")
    adminVm.authorizeDriverByAdmin("drv@matinhos.com", "12345")
    assertTrue(adminVm.uiState.value.adminAuthNotice?.contains("obrigatório", ignoreCase = true) == true)
    adminVm.authorizeCommerceByAdmin("loja@matinhos.com", "12345")
    assertTrue(adminVm.uiState.value.adminCommerceAuthNotice?.contains("obrigatório", ignoreCase = true) == true)

    // 4. Intermediary / no payment gateway notice check
    val disclaimer = com.example.theme.Brand.Copy.PAYMENT_INTERMEDIARY_NOTICE.lowercase()
    assertTrue(disclaimer.contains("intermediário"))
    assertTrue(disclaimer.contains("gateway"))
    assertTrue(disclaimer.contains("não nos responsabilizamos"))
  }

  @Test
  fun `launch MainActivity without crash`() {
    val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
    org.junit.Assert.assertNotNull(controller.get())
  }
}
