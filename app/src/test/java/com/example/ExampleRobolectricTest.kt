package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.Routes
import com.example.model.MainTab
import com.example.model.RidePhase
import com.example.viewmodel.UberViewModel
import org.junit.Assert.assertEquals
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
  fun `smooth angle step never exceeds 15 degrees`() {
    val next = Routes.smoothAngleStep(currentDeg = 175f, targetDeg = -170f, maxDeltaDeg = 15f)
    assertEquals(190f, next, 0.01f)
    val clamped = Routes.smoothAngleStep(currentDeg = 0f, targetDeg = 90f, maxDeltaDeg = 15f)
    assertTrue(clamped <= 15.01f)
  }

  @Test
  fun `launch MainActivity without crash`() {
    val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
    org.junit.Assert.assertNotNull(controller.get())
  }
}
