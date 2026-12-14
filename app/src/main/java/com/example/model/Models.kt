package com.example.model

import com.example.firebase.FirestoreCommerce

data class LatLng(val lat: Double, val lon: Double)

enum class UserRole {
  Client,
  DriverAdmin,
  CommerceAdmin,
  SuperAdmin,
}

enum class AdminTab {
  Overview,
  Drivers,
  Commerces,
  Config,
}

enum class MainTab {
  Home,
  NearbyDrivers,
  Services,
  Activity,
  Account,
}

enum class DispatchMode {
  SingleFriend,
  AllFriends,
}

enum class DriverTab {
  MapHome,
  Rides,
  Clients,
  Settings,
}

enum class CommerceTab {
  Orders,
  Catalog,
  Profile,
}

enum class AppServiceSection(val key: String, val label: String) {
  Delivery("delivery", "Delivery"),
  Hotels("hotels", "Hotéis & Pousadas"),
  Rides("rides", "Corridas"),
}

enum class AppServiceSection(val key: String, val label: String) {
  Delivery("delivery", "Delivery"),
  Hotels("hotels", "Hotéis & Pousadas"),
  Rides("rides", "Corridas"),
}

enum class CommerceCategoryFilter(val key: String, val label: String) {
  All("all", "Tudo"),
  Food("food", "Comida"),
  Drinks("drinks", "Bebidas"),
  Market("market", "Mercearias"),
  Stores("service", "Lojas"),
  Hotel("hotel", "Hotéis & Pousadas"),
}

enum class RidePhase {
  None,
  WhereTo,
  ChooseRide,
  ConfirmPickup,
  FindingRide,
  DriverArriving,
  OnTrip,
  RateTrip,
}

enum class CarVisualType {
  WhiteSedan,
  WhiteNewerSedan,
  WhiteSuv,
  BlackSuv,
  WhitePetSedan,
  WhiteElectricSedan,
}

enum class MapCarStyle {
  WhiteSedan,
  WhiteSuv,
  BlackSuv,
}

enum class ServiceIconKey {
  Ride,
  Reserve,
  Courier,
  Hotel,
  Transit,
  Hourly,
  Shuttle,
  TwoWheels,
  Food,
  Market,
  Store,
}

data class Rider(
  val id: String,
  val name: String,
  val rating: Double,
  val city: String,
  val phone: String,
  val email: String,
  val uberOneActive: Boolean,
)

data class Place(
  val id: String,
  val name: String,
  val address: String,
  val coordinate: LatLng,
  val isRecent: Boolean,
  val category: String,
  val defaultTripMinutes: Int,
)

data class DriverInfo(
  val id: String,
  val name: String,
  val rating: Double,
  val vehicleModel: String,
  val vehicleColor: String,
  val plate: String,
  val isTopRated: Boolean,
  val usesMarcusPhoto: Boolean,
  val pricePerKm: Double = 2.80,
)

data class RideProduct(
  val id: String,
  val name: String,
  val seats: Int,
  val priceUsd: Double,
  val etaMinutes: Int,
  val blurb: String,
  val carVisual: CarVisualType,
  val mapCarStyle: MapCarStyle,
  val driver: DriverInfo,
) {
  val priceFormatted: String
    get() = "R$ " + String.format(java.util.Locale("pt", "BR"), "%.2f", priceUsd)
}

data class PastTrip(
  val id: String,
  val destinationId: String,
  val destinationName: String,
  val destinationAddress: String,
  val dateLabel: String,
  val priceFormatted: String,
  val carLabel: String,
  val routePoints: List<LatLng>,
)

data class ServiceTile(
  val id: String,
  val title: String,
  val subtitle: String,
  val badge: String?,
  val iconKey: ServiceIconKey,
  val opensRideFlow: Boolean,
)

data class ContactPerson(
  val id: String,
  val name: String,
  val initials: String,
  val phone: String,
  val colorHex: Long,
)

data class ChatMessage(
  val id: String,
  val text: String,
  val fromRider: Boolean,
  val timeLabel: String,
)

sealed interface ActiveSheetModal {
  data object None : ActiveSheetModal
  data object PickupTime : ActiveSheetModal
  data object RiderTarget : ActiveSheetModal
  data object SeatOption : ActiveSheetModal
  data object PaymentMethod : ActiveSheetModal
  data object DriverChat : ActiveSheetModal
  data object DriverCall : ActiveSheetModal
  data object ShareTrip : ActiveSheetModal
  data object CustomTip : ActiveSheetModal
  data object UberOnePromo : ActiveSheetModal
  data class ServiceDetail(val service: ServiceTile) : ActiveSheetModal
  data class AccountRowDetail(val title: String, val body: String) : ActiveSheetModal
  data class SavedPlaceDetail(val label: String, val place: Place) : ActiveSheetModal
  data object AddDriver : ActiveSheetModal
  data object AddRide : ActiveSheetModal
  data object ManageFriends : ActiveSheetModal
  data object BecomeDriverCheckout : ActiveSheetModal
  data class CommerceStoreDetail(val commerce: FirestoreCommerce) : ActiveSheetModal
  data object BecomeCommerceCheckout : ActiveSheetModal
  data object BecomeCommerceSetup : ActiveSheetModal
  data object EditClientPhone : ActiveSheetModal
}

data class WhatsAppRideRequest(
  val id: String,
  val passengerName: String,
  val passengerPhone: String,
  val origin: String,
  val destination: String,
  val priceFormatted: String,
  val timeLabel: String,
)

