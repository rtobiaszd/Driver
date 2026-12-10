# Uber Android Clone (Jetpack Compose)

A native Kotlin + Jetpack Compose ride-hailing prototype modeled on Uber's light theme, copy, San Francisco route geometry, live driver approach, trip tracking, and rating/tipping flow.

## File Map
- `app/src/main/java/com/example/theme/Brand.kt` — Wordmark, brand name, and `Copy` strings.
- `app/src/main/java/com/example/theme/Color.kt` — Exact hex tokens (`#000000`, `#FFFFFF`, `#F3F3F3`, `#EEEEEE`, `#5E5E5E`, `#276EF1`, `#FFC043`, `#05A357`).
- `app/src/main/java/com/example/theme/Theme.kt` & `Type.kt` — Material 3 light color scheme, shapes, and typography.
- `app/src/main/java/com/example/model/Models.kt` — Domain models (`Rider`, `Place`, `RideProduct`, `DriverInfo`, `PastTrip`, `ServiceTile`, `ContactPerson`).
- `app/src/main/java/com/example/data/Routes.kt` — SF trip & approach coordinates, arc route generator, and polyline interpolation/heading math.
- `app/src/main/java/com/example/data/Fixtures.kt` & `AppDataSource.kt` — `AppDataSource` protocol and deterministic `FixtureDataSource`.
- `app/src/main/java/com/example/data/DemoScript.kt` — HOOK MODE choreography timestamps (4.4s sequence).
- `app/src/main/java/com/example/viewmodel/UberViewModel.kt` — State holder and ride flow / HOOK MODE engine.
- `app/src/main/java/com/example/components/` — `SfRouteMap.kt`, `VehicleVisuals.kt`, `UberWordmark.kt`, `UberModals.kt`.
- `app/src/main/java/com/example/features/` — `home/`, `services/`, `activity/`, `account/`, and `ride/` (`WhereToScreen`, `ChooseRideSheet`, `ConfirmPickupSheet`, `FindingRideSheet`, `DriverArrivingSheet`, `OnTripSheet`, `RateTripScreen`, `RideFlowOverlay`).

## How to Customize
- **Rename or re-copy**: Edit `Brand.WORDMARK`, `Brand.Copy`, `res/values/strings.xml`, and `metadata.json`.
- **Recolor**: Edit `UberColors` in `theme/Color.kt`.
- **Add or edit a ride product**: Add/edit a `RideProduct` entry in `Fixtures.products` (with price, seats, blurb, `CarVisualType`, `MapCarStyle`, and `DriverInfo`).

## 3 One-Prompt Remixes
1. *"Uber for Boats"* — Swap SF street grid/cars for San Francisco Bay ferry routes and top-down watercraft icons in `Routes.kt` and `VehicleVisuals.kt`.
2. *"Uber for Helicopters"* — Replace ground routes with straight-line helipad arcs and helipad pickup pins in `Routes.kt` and `Fixtures.kt`.
3. *"Uber for Pet Ambulance"* — Recolor accent tokens in `Color.kt` and customize `Fixtures.products` for VetVan, PetXL, and Emergency Care.
