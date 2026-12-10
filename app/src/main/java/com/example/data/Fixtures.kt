package com.example.data

import com.example.model.CarVisualType
import com.example.model.ContactPerson
import com.example.model.DriverInfo
import com.example.model.LatLng
import com.example.model.MapCarStyle
import com.example.model.PastTrip
import com.example.model.Place
import com.example.model.RideProduct
import com.example.model.Rider
import com.example.model.ServiceIconKey
import com.example.model.ServiceTile

object Fixtures {
  val rider =
    Rider(
      id = "rider_client",
      name = "Cliente Ubertinho",
      rating = 5.00,
      city = "Matinhos",
      phone = "(41) 99999-0148",
      email = "contato@ubertinho.com",
      uberOneActive = true,
    )

  val driverSabrina =
    DriverInfo(
      id = "drv_sabrina",
      name = "Sabrina Mengarda",
      rating = 5.00,
      vehicleModel = "Renault Kwid Intense",
      vehicleColor = "Branco",
      plate = "BDB3C56",
      isTopRated = true,
      usesMarcusPhoto = false,
    )

  val places: List<Place> =
    listOf(
      Place(
        id = "caioba",
        name = "Praia de Caiobá",
        address = "Av. Atlântica, Matinhos",
        coordinate = LatLng(37.79524, -122.39390),
        isRecent = true,
        category = "Praia",
        defaultTripMinutes = 12,
      ),
      Place(
        id = "centro_matinhos",
        name = "Centro de Matinhos",
        address = "Rua da Matriz, Matinhos",
        coordinate = LatLng(37.76142, -122.42410),
        isRecent = true,
        category = "Centro",
        defaultTripMinutes = 7,
      ),
      Place(
        id = "balneario_mansion",
        name = "Balneário Flórida",
        address = "Rod. Matinhos - Caiobá",
        coordinate = LatLng(37.76801, -122.38770),
        isRecent = true,
        category = "Balneário",
        defaultTripMinutes = 15,
      ),
      Place(
        id = "residencia",
        name = "Casa",
        address = "Rua Principal, Matinhos",
        coordinate = LatLng(37.75903, -122.42579),
        isRecent = false,
        category = "Casa",
        defaultTripMinutes = 5,
      ),
    )

  val products: List<RideProduct> =
    listOf(
      RideProduct(
        id = "ubertinho_kwid",
        name = "Ubertinho Kwid",
        seats = 4,
        priceUsd = 15.00,
        etaMinutes = 3,
        blurb = "Renault Kwid Intense · Sem taxas",
        carVisual = CarVisualType.WhiteSedan,
        mapCarStyle = MapCarStyle.WhiteSedan,
        driver = driverSabrina,
      ),
    )

  val pastTrips: List<PastTrip> =
    listOf(
      PastTrip(
        id = "trip_1",
        destinationId = "caioba",
        destinationName = "Praia de Caiobá",
        destinationAddress = "Av. Atlântica",
        dateLabel = "Hoje · 10:15 AM",
        priceFormatted = "R$ 15,00",
        carLabel = "Ubertinho Kwid",
        routePoints = Routes.tripDoloresToFerryBuilding,
      ),
    )

  val services: List<ServiceTile> =
    listOf(
      ServiceTile("svc_ride", "Corrida", "Kwid Intense com Sabrina", null, ServiceIconKey.Ride, true),
    )

  val contacts: List<ContactPerson> =
    listOf(
      ContactPerson("c1", "Sabrina Mengarda", "SM", "(41) 99999-0191", 0xFF276EF1),
    )
}
