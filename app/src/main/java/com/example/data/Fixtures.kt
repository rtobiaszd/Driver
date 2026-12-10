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
      name = "Passageiro",
      rating = 5.00,
      city = "Matinhos",
      phone = "",
      email = "",
      uberOneActive = false,
    )

  val defaultDriver =
    DriverInfo(
      id = "unlinked",
      name = "Motorista Parceiro",
      rating = 5.00,
      vehicleModel = "Veículo Particular",
      vehicleColor = "Branco",
      plate = "---",
      isTopRated = true,
      usesMarcusPhoto = false,
    )

  val places: List<Place> =
    listOf(
      Place(
        id = "caioba",
        name = "Praia de Caiobá",
        address = "Av. Atlântica, Matinhos - PR",
        coordinate = LatLng(-25.8285, -48.5283),
        isRecent = true,
        category = "Praia",
        defaultTripMinutes = 12,
      ),
      Place(
        id = "centro_matinhos",
        name = "Centro de Matinhos",
        address = "Rua da Matriz, Matinhos - PR",
        coordinate = LatLng(-25.8175, -48.5428),
        isRecent = true,
        category = "Centro",
        defaultTripMinutes = 7,
      ),
      Place(
        id = "balneario_florida",
        name = "Balneário Flórida",
        address = "Av. Juscelino Kubitschek, Matinhos - PR",
        coordinate = LatLng(-25.8050, -48.5520),
        isRecent = true,
        category = "Balneário",
        defaultTripMinutes = 15,
      ),
      Place(
        id = "pico_matinhos",
        name = "Pico de Matinhos",
        address = "Praia Brava, Matinhos - PR",
        coordinate = LatLng(-25.8336, -48.5322),
        isRecent = false,
        category = "Praia",
        defaultTripMinutes = 10,
      ),
    )

  val products: List<RideProduct> =
    listOf(
      RideProduct(
        id = "ubertinho_kwid",
        name = "Corrida Direta",
        seats = 4,
        priceUsd = 15.00,
        etaMinutes = 3,
        blurb = "Sem taxas de aplicativo",
        carVisual = CarVisualType.WhiteSedan,
        mapCarStyle = MapCarStyle.WhiteSedan,
        driver = defaultDriver,
      ),
    )

  val pastTrips: List<PastTrip> = emptyList()

  val services: List<ServiceTile> =
    listOf(
      ServiceTile("svc_ride", "Corrida", "Viagem direta com seu motorista", null, ServiceIconKey.Ride, true),
      ServiceTile("svc_become_driver", "Ser Motorista", "Plano mensal R$ 50/mês para rodar", "Novo", ServiceIconKey.TwoWheels, false),
    )

  val contacts: List<ContactPerson> = emptyList()
}
