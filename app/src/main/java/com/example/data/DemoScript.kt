package com.example.data

object DemoScript {
  const val FERRY_BUILDING_ID = "caioba"
  const val UBERX_ID = "ubertinho_kwid"
  const val COMFORT_ID = "ubertinho_kwid"
  const val UBERXL_ID = "ubertinho_kwid"
  const val BLACK_ID = "ubertinho_kwid"

  // HOOK MODE timeline in milliseconds from tap
  const val T_SELECT_COMFORT_MS = 350L
  const val T_SELECT_UBERXL_MS = 650L
  const val T_SCROLL_START_MS = 900L
  const val SCROLL_DURATION_MS = 350
  const val T_SELECT_BLACK_MS = 1400L
  const val T_CHOOSE_BLACK_MS = 1800L
  const val T_MATCHED_MS = 2400L
  const val T_APPROACH_START_MS = 2500L
  const val T_APPROACH_END_MS = 4300L
  const val T_ARRIVED_MS = 4400L

  // Standard (non-hook) animation durations
  const val NORMAL_FINDING_DURATION_MS = 2600L
  const val NORMAL_APPROACH_DURATION_MS = 12_000L
  const val NORMAL_TRIP_DURATION_MS = 20_000L
}
