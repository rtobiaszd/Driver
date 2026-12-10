package com.example.data

import com.example.model.ContactPerson
import com.example.model.PastTrip
import com.example.model.Place
import com.example.model.RideProduct
import com.example.model.Rider
import com.example.model.ServiceTile

interface AppDataSource {
  fun getRider(): Rider
  fun getPlaces(): List<Place>
  fun getProducts(): List<RideProduct>
  fun getPastTrips(): List<PastTrip>
  fun getServices(): List<ServiceTile>
  fun getContacts(): List<ContactPerson>
}

class FixtureDataSource : AppDataSource {
  override fun getRider(): Rider = Fixtures.rider
  override fun getPlaces(): List<Place> = Fixtures.places
  override fun getProducts(): List<RideProduct> = Fixtures.products
  override fun getPastTrips(): List<PastTrip> = Fixtures.pastTrips
  override fun getServices(): List<ServiceTile> = Fixtures.services
  override fun getContacts(): List<ContactPerson> = Fixtures.contacts
}
