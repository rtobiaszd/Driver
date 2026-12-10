package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.Routes
import com.example.model.DriverTab
import com.example.model.MainTab
import com.example.model.RidePhase
import com.example.viewmodel.UberViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    assertEquals("Ubertinho", appName)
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
  fun `qr code payload extractor parses ubertinho driver links`() {
    assertEquals("UB9X4K", com.example.components.extractCodeFromQrPayload("ubertinho://driver/ub9x4k"))
    assertEquals("UB9X4K", com.example.components.extractCodeFromQrPayload("  ub9x4k  "))
  }

  @Test
  fun `launch MainActivity without crash`() {
    val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
    org.junit.Assert.assertNotNull(controller.get())
  }
}
