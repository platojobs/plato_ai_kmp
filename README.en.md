# Shiguang Life（拾光生活 / shiguang-life）

[简体中文](README.md) | English

A single-module Android sample app for local life services: browse merchants, search, sort by distance, select services and place orders, move orders through statuses, apply coupons, read messages, manage favorites, and configure permissions. The Gradle root project is named `plato-ai-kmp`, but the repository currently contains only one Android module, `:app`, with no Kotlin Multiplatform targets. The application ID is `com.platojobs.life`.

## Screens and features

| Screen | Actual behavior |
| --- | --- |
| Home `HomeFragment` | Auto-scrolling banners (configurable to open a search keyword or a specific merchant), 8 category entries, flash deals, merchant recommendations, pull-to-refresh, offline notice |
| Nearby `NearbyFragment` | Requests location permission, computes distances, sorts by default/distance/rating/sales, degrades when permission is denied |
| Orders `OrdersFragment` | Filters all/pending payment/to be used/completed/canceled orders; a top search box filters by merchant, item, order id or note; inline actions and pull-to-refresh; paid, unused orders can request a refund; payment lets you choose WeChat Pay/Alipay/balance |
| Order detail `OrderDetailActivity` | Status card, redemption code (QR + 6-digit number), line items, amounts and discount, contact info, appointment time, order note, payment method, status timeline; pay/cancel/complete/refund/order again/review; order again refills the previous items |
| Messages `MessagesFragment` | System and promotional messages; unread count is shown as a bottom-navigation badge |
| Profile `ProfileFragment` | Nickname editing, favorites, coupons, addresses, privacy/settings entries, summary counts |
| Merchant detail `MerchantDetailActivity` | Radial rating, tag flow, user reviews, service quantity stepper, coupon claiming, contact address and appointment time selection at checkout, bottom checkout bar |
| Search `SearchActivity` | Hot keywords, search history, live merchant matching |
| Favorites / coupons / addresses | Favorite merchants, user coupons (usable/used/expired), address CRUD and default address |
| Settings / policy `SettingsActivity` / `PolicyActivity` | Notification and location permission status, dark-mode switching, image cache clearing, privacy policy and terms from local HTML |

A privacy consent dialog appears on first launch. After consent, seed data is refreshed once with `forceRefresh = true`.

## Requirements

| Item | Value |
| --- | --- |
| JDK | 17 (`compileOptions` and Kotlin `jvmTarget` are both 17) |
| Gradle | 8.14.3 (use the bundled `gradlew`) |
| Android Gradle Plugin | 8.13.1 |
| Kotlin | 2.2.21 |
| KSP | 2.2.21-2.0.5 |
| compileSdk / targetSdk | 36 / 36 |
| minSdk | 26 (Android 8.0) |
| Android SDK | Platform 36 must be installed; CLI builds need `sdk.dir` in `local.properties` |
| applicationId | `com.platojobs.life` (debug build appends `.debug`) |
| versionCode / versionName | 1 / 1.0.0 (debug build appends `-debug`) |

> If your default `JAVA_HOME` points to JDK 25 or newer, Kotlin 2.2.21 fails to parse the version string (e.g. `25.0.4.1`) and the build stops. Run Gradle with JDK 17/21 explicitly, e.g. `JAVA_HOME=/path/to/jdk-21 ./gradlew :app:assembleDebug`.

## Build and run

```bash
# Debug build
./gradlew :app:assembleDebug

# Install to a connected device or emulator
./gradlew :app:installDebug

# Release build (no signing config yet; output is unsigned)
./gradlew :app:assembleRelease
```

The debug APK is written under `app/build/outputs/apk/debug/`. You can also open the repository root in Android Studio, let Gradle sync, and run the `app` configuration.

The repository currently has no `src/test` or `src/androidTest` cases. `junit:junit:4.13.2` is declared as `testImplementation`.

## Tech stack

| Layer | Implementation and version |
| --- | --- |
| Language / UI | Kotlin 2.2.21, Android Views (XML + ViewBinding), Material Components 1.13.0 |
| Base libraries | core-ktx 1.17.0, AppCompat 1.7.1, Fragment 1.8.9, Activity 1.11.0, ConstraintLayout 2.1.0 |
| Lists and containers | RecyclerView 1.4.0, ViewPager2 1.0.0, SwipeRefreshLayout 1.1.0 |
| Lifecycle and coroutines | Lifecycle 2.9.4, kotlinx-coroutines-android 1.10.2 |
| Local database | Room 2.8.5 (KSP), database `life.db`, version 4, schemas exported to `app/schemas` |
| Key-value storage | DataStore Preferences 1.2.1, file name `life_prefs` |
| Networking | Retrofit 2.11.0 + Moshi 1.15.2 + OkHttp 4.12.0 |
| Images | Coil 2.7.0 |
| Redemption code | ZXing core 3.5.3 (local QR rendering, no network) |
| Dependency injection | Hand-written `AppContainer`; no Hilt/Koin |
| Navigation | Single Activity with multiple Fragments; `MainActivity` manages the 5 main tabs with `add/hide/show`; no Navigation component |

## Project layout

```text
app/src/main/
├── java/com/platojobs/life/
│   ├── LifeApplication.kt          # AppContainer init, Coil config, initial seed sync
│   ├── MainActivity.kt             # Bottom navigation and 5 main Fragments
│   ├── core/
│   │   ├── data/                   # Repositories: merchant, order, message, coupon, address, seed, preferences
│   │   ├── db/                     # RoomDatabase, DAOs, entities
│   │   ├── di/AppContainer.kt      # Manual dependency injection
│   │   ├── location/               # System LocationManager wrapper and Haversine distance
│   │   ├── network/                # Retrofit ApiClient, NetworkMonitor, DTOs
│   │   ├── notification/           # Order notification channel and notifications
│   │   ├── permission/             # Location/notification permission checks
│   │   ├── ui/                     # BaseFragment<VB>, shared extensions, custom views, adapters
│   │   ├── model/                  # Domain models
│   │   └── util/                   # Money/time formatters
│   └── feature/                    # home/nearby/orders/orderdetail/messages/profile/merchant/search/...
├── assets/
│   ├── seed/home.json              # Bundled seed data (identical to repository-root data/home.json)
│   └── policy/*.html               # Privacy policy and terms
└── res/                            # layout, drawable, values, values-night, menu, xml
```

## Data source and offline behavior

- Remote seed endpoint: `GET https://raw.githubusercontent.com/platojobs/shiguang-life/main/data/home.json`, built from `BuildConfig.API_BASE_URL` plus Retrofit's `data/home.json` path.
- `SeedRepository.ensureSeeded()` decision order:
  1. Privacy accepted and network available: request the remote endpoint with a 12-second timeout; on success write to Room.
  2. Remote failure with existing merchant data: keep the local cache and return the failure reason without overwriting it.
  3. Privacy accepted but offline, with existing data and `forceRefresh`: return a failure instead of overwriting with the asset.
  4. Everything else (privacy not accepted, first launch, or remote failure with no local data): read `assets/seed/home.json` and write it to Room.
- The UI only observes Room/DataStore `Flow`s, so cached data remains browsable offline.
- Current seed size: 3 banners, 8 categories, 4 flash deals, 6 hot keywords, 4 messages, 12 merchants.
- Banners support two click targets: `merchantId` opens merchant detail, `keyword` opens search; when both are empty the title is used as the search keyword.
- Merchant covers are not network images: `coverKey` resolves to a local `res/drawable-nodpi/` resource through Coil, with a placeholder fallback.
- `data/home.json` at the repository root is the remotely hosted copy; `app/src/main/assets/seed/home.json` is the offline copy. Keep both in sync when editing seed data.
- Before privacy consent, first launch uses the asset seed. After consent, `MainActivity` forces one remote refresh.

Network settings (`ApiClient`): 10-second connect timeout, 15-second read/write timeouts, retry on connection failure. Debug builds add OkHttp BASIC logging. Requests always send `Accept: application/json` and `User-Agent: LifeAndroid/1.0`.

## Local data

Room database `life.db` (version 6, with `MIGRATION_1_2` through `MIGRATION_5_6`) has 7 tables:

- `merchants`: merchant info, rating, distance, tags, services and coupons as JSON
- `orders`: line items, amount, status, coupon discount fields, appointment time (`appointmentAt`, 0 means ASAP), payment method (`payMethod`)
- `messages`: message content and read state
- `user_coupons`: user coupons, used timestamp, related order
- `addresses`: contact/delivery addresses
- `reviews`: order reviews (1-5 stars and text), keyed by `orderId`, at most one per order
- `content_cache`: JSON cache for banners, categories, flash deals and hot keywords

DataStore `life_prefs` stores the nickname, privacy consent state (`privacy_accepted`), theme mode (`theme_mode`) and up to 8 search-history entries.

Dark mode offers three options: follow system, light and dark. The Settings row shows the current option; tapping it opens a single-choice dialog that applies the change immediately and persists it to DataStore. On startup the saved mode is read synchronously before the first Activity is created and applied through `AppCompatDelegate.setDefaultNightMode`, avoiding a theme flash on cold start.

Order creation writes the order and marks the coupon as used in one transaction. Canceling an unpaid order returns its coupon. The checkout dialog selects the default address, lets you switch between saved addresses or add one inline, and stores the contact name, phone and address on the order for display in order details. You can also enter an optional note of up to 50 characters, which is saved with the order and shown in the "note" row on order detail; when left blank it falls back to "show the order number at the store". Pay, cancel and complete only update local state and simulate notifications; there is no real payment or backend order service. The orders page search box combines with the status tabs and matches merchant name, item name, order id and note; clearing the keyword restores all orders under the current tab.

Checkout also lets you pick an appointment time: the default is "arrive ASAP", or you can book a 30-minute slot within the next 7 days based on the merchant's business hours (overnight ranges such as `17:00 - 03:00` are supported, and today only shows slots at least 30 minutes away). The appointment is stored on the order and shown in the order list, the "appointment time" row and "to be used" hint on order detail, and the payment-success message.

"Pay" opens a shared payment-method dialog (WeChat Pay / Alipay / balance) used by both the order list and order detail. Payment is simulated locally with no real charge; the chosen method is stored on the order after payment and shown on order detail and in the payment-success message.

Paid, unused orders show a "redemption code" card at the top of order detail: both the QR payload and the 6-digit code are derived deterministically from the order id (`SHIGUANG|ORDER|<id>|<code>`), so nothing extra is stored. The QR is rendered locally with ZXing and works offline.

Paid but unused orders can request a refund: the status becomes "Refunded" (shown under the "Canceled" filter), the occupied coupon is returned automatically, and a refund notification is added to the message center. Refunds are simulated locally; no real refund service is called.

Completed orders can be reviewed from the order list or order detail. A 1-5 star rating and up to 200 optional characters are written to the `reviews` table, with one review per order. Reviews appear in the "My review" card on order detail and in the "User reviews" section on merchant detail; reviewed orders no longer show the review entry.

"Order again" loads the original order and refills the merchant detail cart with the services that are still available, using current prices and the original quantities (up to 9 per service). It reports how many items were added; unavailable services are skipped, and if none remain the user is asked to pick again. The cart can still be adjusted before checkout.

## XML + ViewBinding vs. pure Kotlin view construction

The project deliberately keeps both approaches. Their boundaries are:

### XML + ViewBinding (the default)

Used by `MainActivity`, the 5 main Fragments, `MerchantDetailActivity`, `SearchActivity`, `CouponsActivity`, `FavoritesActivity`, `AddressActivity`, `SettingsActivity`, `PolicyActivity`, `dialog_address.xml`, and every `item_*.xml` list item.

How it is wired:

- `app/build.gradle.kts` enables `buildFeatures.viewBinding = true`.
- Activities use `ActivityXxxBinding.inflate(layoutInflater)` and `setContentView(binding.root)`.
- Fragments extend `BaseFragment<VB>`, create the binding in `inflateBinding()`, and clear it in `onDestroyView()` so a Fragment never retains a View.
- RecyclerView ViewHolders hold the `ItemXxxBinding` directly, e.g. `BannerAdapter.VH`.

Best for:

- Stable, complex pages with many controls and deep hierarchies that benefit from ConstraintLayout constraints.
- Reusable list items where layout and binding code stay separate.
- Android Studio layout preview, `values-night` and other resource qualifiers, and localized strings.
- Team maintenance: layout diffs are easier to review than large blocks of Kotlin construction code.
- Most forms, lists, detail pages and settings screens.

### Pure Kotlin view construction

Used by the entire `OrderDetailActivity`; also by the home banner dots (`HomeFragment.rebuildDots()`) and Canvas drawing inside custom views.

How it is wired:

- Instantiate `LinearLayout`, `TextView`, `MaterialCardView`, `MaterialButton`, etc., set `LayoutParams`, colors, text sizes and click listeners, then call `addView`.
- `OrderDetailActivity` first builds a `LinearLayout + ScrollView + bottomBar` scaffold, then rebuilds the status, item, info and timeline cards based on `OrderStatus`.
- Its `OrderTimelineView` is also created in code and rendered through `setSteps(steps, currentIndex)`.

Best for:

- Pages whose sections appear, disappear or reorder heavily at runtime, such as order-detail actions changing with status.
- One-off, highly customized presentation pages whose structure is not worth freezing in XML.
- Keeping construction and state rendering in one place, avoiding layout files and ID lookups.
- Custom measurement/drawing (`onMeasure` / `onDraw`), which can only live in Kotlin.

Not suitable for complex static forms, pages that need frequent preview, or reusable list items; pure code increases layout-parameter noise and hurts readability there.

The two approaches are not mutually exclusive. `FlowLayout` and `RadialScoreView` are custom views declared in XML and accessed through ViewBinding, while `OrderTimelineView` is instantiated inside the pure-code page. The decision should be based on structural stability and reuse, not technical limits.

## Permissions

| Permission | Purpose |
| --- | --- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Fetch remote seed data and observe network state for offline notices |
| `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION` | Compute distances and sort the Nearby screen; degrade gracefully without permission |
| `POST_NOTIFICATIONS` | Order paid notification on Android 13+ |

Location uses the system `LocationManager`, not Google Play Services. `requestCurrentLocation()` times out after 8 seconds, prefers a last-known location from the past 30 minutes, and returns `null` so the screen can fall back.

## Build configuration notes

- `debug`: `applicationIdSuffix = ".debug"`, `versionNameSuffix = "-debug"`, OkHttp BASIC logging enabled.
- `release`: `isMinifyEnabled = false`, `isShrinkResources = false`; `proguard-rules.pro` exists but shrinking/obfuscation is off, and no `signingConfig` is configured.
- Theme is Material3 DayNight, with dark colors from `values-night/colors.xml`. The "Dark mode" row in Settings switches instantly between follow system / light / dark; the choice is persisted in DataStore and applied on the next launch.
- Room schema location is set by the KSP argument `room.schemaLocation=app/schemas`, with `room.incremental=true`.

## Known limits

- Seed data and merchant content are demo data, not real businesses.
- Pay, cancel, complete and refund are local state changes; no real transactions occur.
- The remote source is a GitHub raw URL; when unreachable, the app depends on the bundled asset cache.
- Release builds are unsigned, and the repository currently has no automated tests.
