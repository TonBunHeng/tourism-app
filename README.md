# AngkorVerses Android App

The native Android app for **travellers**. It uses the same Laravel API (`/api/travel/*`) as the travel website, so accounts, bookings, trips and favourites are the same in both places.

Business owners manage their businesses on the website only (the Business Hub). If an owner signs in here, the app signs them out and asks them to use the website.

- **Language and SDK:** Java 11, min SDK 24, target SDK 36
- **Libraries:** Retrofit + Gson + OkHttp, Glide, OSMDroid (OpenStreetMap, no API key), ZXing (KHQR and voucher QR codes), Google Sign-In, Pusher client (real-time)
- **Languages:** English, French, Khmer; light and dark theme

## Features

| Tab or screen | What it does |
|---|---|
| Home, Explore | Destinations by category, search, popular places, place details with reviews |
| Plan & book | Tour packages, local guides, events and festivals, local businesses, photo gallery (likes, comments, replies) |
| Smart Map | Nearby cafes, hotels, restaurants and temples on OpenStreetMap; live GPS and routes |
| Trips | Trip planner with days, stops, budget, reordering and AI-made plans |
| Bookings and payments | Book places, tours, guides and businesses; pay with ABA KHQR or a card; vouchers, cancellation and refunds |
| Profile | Edit profile and photo, payment history, wishlist, travel badges, notifications and settings, help centre, account deletion request |
| AI | Chat with the AI assistant (history saved per account; weather, exchange rate, transport and event cards, and notices when a source is unavailable), plus Travel Tools: For you, itinerary, search, summary, exchange rate, getting around, festivals & events, weather (by province or your location). Same API as the web; contract and error codes in the web repo's `docs/ai-travel-services.md` |

## Build and run

Open this folder in Android Studio and press **Run**, or build from the command line with Android Studio's JDK:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:assembleDebug          # APK in app/build/outputs/apk/debug/
./gradlew :app:testDebugUnitTest      # unit tests
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The backend must be running (see the [platform README](../tourism/docs/README.md)):

```bash
cd ../tourism/tourism-backend-api && php artisan serve --host=0.0.0.0 --port=8000
```

## How the app finds the API

| Where the app runs | API address |
|---|---|
| Emulator | Always `http://10.0.2.2:8000/api/` (the emulator's alias for your computer) |
| Phone on the same Wi-Fi | Set when the app is built: `api.baseUrl` from `local.properties` if present, otherwise your computer's current Wi-Fi IP |
| Phone on USB, no address found | `http://127.0.0.1:8000/api/`; run `adb reverse tcp:8000 tcp:8000` |

The computer's Wi-Fi IP changes when you switch networks. **After switching networks, rebuild and reinstall the app.** To fix the address yourself, add this line to `local.properties` (which is not committed):

```properties
api.baseUrl=http://192.168.1.20:8000/api/
```

The value is built into `BuildConfig.API_BASE_URL` (see `app/build.gradle` and `data/remote/ApiClient.java`).

If the phone shows no data:

1. On the phone's browser, open `http://<computer-ip>:8000/api/health`. If it does not load, the backend was not started with `--host=0.0.0.0`, or the phone is on a different network.
2. Check that the app was rebuilt after the last network change.
3. Watch requests with `adb logcat | grep okhttp`.

## Optional setup

- **Google sign-in:** put the web OAuth client ID (the same value as `GOOGLE_CLIENT_ID` in the backend `.env`) in `app/src/main/res/values/config_google.xml`. The Google project also needs an Android OAuth client for `com.example.smarttourismapp` and your signing SHA-1. While it is empty, the Google button explains that it is not set up.
- **Real-time updates:** the app connects to a Laravel Reverb/Pusher WebSocket on port 8080. Without one, it logs connection warnings and keeps working by polling `travel/sync/pulse`.

## Test account

Traveller: `vit.vong@example.com` / `password123` (created by `php artisan migrate --seed`).

## Code layout

```text
app/src/main/java/com/example/smarttourismapp/
├── data/
│   ├── remote/        # ApiClient (base URL, auth header, 401 handling), ApiService, TravelApi, AiApiService, real-time
│   ├── repository/    # AuthRepository, SavedRepository, FavoriteSync, AI chat history, ...
│   └── local/         # preferences (SessionManager) and the local database
├── model/             # data classes
├── ui/
│   ├── auth/          # sign in, register, Google sign-in
│   ├── traveller/     # TravellerMainActivity and its screens: discover, booking, trips, map, account, ai, tools
│   └── notifications/, onboarding/, splash/, common/, adapters/
└── utils/             # Json helpers, dates, themes, languages, markdown for AI replies, ...
```

Most traveller screens read responses as raw JSON (`TravelApi` returns `JsonObject`, read with `utils.Json`), so a new field in the API does not break the app.
