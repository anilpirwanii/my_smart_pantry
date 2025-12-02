# My Smart Pantry Pal

My Smart Pantry is an Android app that helps users manage what they buy, what they have at home, and how much they are spending each month. It combines pantry management, receipt scanning, monthly budget tracking, and recipe suggestions into a single app.
Developed for CMPT 362 Final Project (Group 20: Anil, Arsh, Andy, Jasleen, Vishwa)

## Description

My Smart Pantry lets users sign up with email, scan product barcodes and receipts with CameraX, store pantry and purchase data in Firebase Firestore, track monthly budgets, and browse or save recipes in a personal cookbook, all within a single, consistent UI.

## Project Overview

It is built as an Android development project to practice real-world concepts like:
- Firebase Authentication & Firestore
- MVVM-style repositories
- RecyclerView with grouped / aggregated views
- CameraX, ML Kit Barcode Scanning
- Retrofit + external REST APIs (Open Food Facts)
- Firebase Cloud Functions + Google Cloud Document AI
- Kotlin coroutines and Flows

## Features

### Authentication & Onboarding
- Email / password **sign up** and **login**.
- Profile screen with **user details** and **dietary preferences**.
- App settings persisted per user (e.g., units, preferences).

### Pantry Management
- View all pantry items in a structured list.
- Manual entry of new items (name, quantity, expiry, category, etc.).
- Barcode scanning using **CameraX** to quickly add products (via OpenFoodFacts).
- Individual pantry item detail screen for editing or deleting items.

### Receipt Scanning
- Capture a picture of a receipt using **CameraX**.
- Send the image to a backend **receipt-parsing API** (Firebase Cloud Function + Google Document AI).
- Parsed results include:
  - Store name  
  - Purchase date  
  - Line-item names and prices  
  - Totals 
- Parsed items can be reviewed and saved into Firestore as purchases and linked to pantry items.

### Monthly Budget & Spending
- Set and update **monthly budgets**.
- Track **total spending per month**.
- View **monthly history** and purchases list with sorting and filtering.
- Uses a ViewPager / tabs for quick navigation between **Budget**, **Pantry**, and **Recipes**.

### Recipes & Cookbook
- Browse a list of recipes.
- View detailed recipes (ingredients and instructions).
- Save recipes to a **Saved Recipes** list (personal cookbook).
- Recipes UI is consistent with the Budget and Pantry fragments.

### Stores & Maps
- Stores screen with a **Google Map** showing nearby or saved grocery stores.

### Settings
- Settings screen backed by a `SettingsViewModel`.
- User-specific settings persisted in Firestore (user document).
- Consistent UI styling across Settings, Profile, Budget, Pantry, and Recipes screens.

## Libraries Used

- **AndroidX & UI**
  - `androidx.core:core-ktx`
  - `androidx.appcompat:appcompat`
  - `com.google.android.material:material`
  - `androidx.constraintlayout:constraintlayout`
  - `androidx.viewpager2:viewpager2`
  - `androidx.preference:preference-ktx`
  - `androidx.recyclerview:recyclerview` (transitive via AndroidX UI)

- **Architecture & Lifecycle**
  - `androidx.lifecycle:lifecycle-livedata-ktx`
  - `androidx.lifecycle:lifecycle-viewmodel-ktx`
  - `androidx.navigation:navigation-fragment-ktx`
  - `androidx.navigation:navigation-ui-ktx`

- **Firebase**
  - `com.google.firebase:firebase-bom`
  - `com.google.firebase:firebase-auth-ktx`
  - `com.google.firebase:firebase-database-ktx`
  - `com.google.firebase:firebase-firestore-ktx`
  - `com.google.firebase:firebase-storage-ktx`

- **Persistence**
  - `androidx.room:room-runtime`
  - `androidx.room:room-ktx`
  - `androidx.datastore:datastore-preferences`
  - `androidx.work:work-runtime-ktx`

- **Networking**
  - `com.squareup.retrofit2:retrofit`
  - `com.squareup.retrofit2:converter-gson`
  - `com.squareup.okhttp3:logging-interceptor`
  - `com.squareup.okhttp3:okhttp` (via version catalog)

- **Image Loading**
  - `com.github.bumptech.glide:glide`

- **Authentication & Google Services**
  - `com.google.android.gms:play-services-auth`

- **Camera & Vision**
  - `androidx.camera:camera-core`
  - `androidx.camera:camera-camera2`
  - `androidx.camera:camera-lifecycle`
  - `androidx.camera:camera-view`
  - `androidx.camera:camera-extensions`
  - `com.google.guava:guava` (for `ListenableFuture` used by CameraX)
  - `com.google.mlkit:barcode-scanning`
  - `com.google.android.gms:play-services-mlkit-text-recognition`

- **Maps & Location**
  - `com.google.android.gms:play-services-maps`
  - `com.google.android.gms:play-services-location`
  - `com.google.android.libraries.places:places`

- **Testing**
  - `junit:junit`
  - `androidx.test.ext:junit`
  - `androidx.test.espresso:espresso-core`


## Project Structure

High-level structure (from `app/src/main/java/com/example/mysmartpantry`):

```text
com.example.mysmartpantry
├─ data
│  └─ remote
│     ├─ EventBootstrap.kt
│     ├─ FirestoreBudgetRepository.kt
│     ├─ FirestorePantryRepository.kt
│     ├─ FirestorePurchaseRepository.kt
│     ├─ FirestoreReceiptRepository.kt
│     ├─ FirestoreRecipeRepository.kt
│     ├─ FirestoreSettingsRepository.kt
│     ├─ FirestoreUserRepository.kt
│     └─ UserBootstrap.kt
│
├─ domain
│  ├─ AppPreferences.kt
│  ├─ BudgetRepository.kt
│  ├─ Purchase.kt
│  ├─ PurchaseRepository.kt
│  ├─ SavedRecipe.kt
│  ├─ Store.kt
│  ├─ UserModels.kt
│  └─ UserRepository.kt
│
├─ ui
│  └─ main
│     ├─ budget
│     │  ├─ AddPurchaseBottomSheet.kt
│     │  ├─ BudgetFragment.kt
│     │  ├─ BudgetViewModel.kt
│     │  ├─ BudgetViewModelFactory.kt
│     │  ├─ MonthlyHistoryAdapter.kt
│     │  ├─ MonthlyHistoryBottomSheet.kt
│     │  ├─ PurchaseAdapter.kt
│     │  ├─ SetBudgetBottomSheet.kt
│     │  ├─ SortMode.kt
│     │  └─ SortPurchasesBottomSheet.kt
│     │
│     ├─ pantry
│     │  ├─ APIClient.kt
│     │  ├─ EditPantryItemActivity.kt
│     │  ├─ ManualEntryActivity.kt
│     │  ├─ OpenFoodFactsResponse.kt
│     │  ├─ PantryAdapter.kt
│     │  ├─ PantryFragment.kt
│     │  ├─ PantryIndividualAdapter.kt
│     │  ├─ PantryIndividualDetailActivity.kt
│     │  ├─ pantryUtils.kt
│     │  ├─ ProductApiService.kt
│     │  ├─ ReceiptScanActivity.kt
│     │  └─ ScannedItemsAdapter.kt
│     │
│     ├─ recipes
│     │  ├─ RecipeDetailFragment.kt
│     │  ├─ RecipesAdapter.kt
│     │  ├─ RecipesFragment.kt
│     │  ├─ RecipesViewModel.kt
│     │  ├─ SavedRecipesAdapter.kt
│     │  └─ SavedRecipesFragment.kt
│     │
│     ├─ settings
│     │  ├─ DietaryPrefsDialogFragment.kt
│     │  ├─ ProfileActivity.kt
│     │  ├─ SettingsFragment.kt
│     │  ├─ SettingsViewModel.kt
│     │  └─ SettingsVmFactory.kt
│     │
│     ├─ stores
│     │  └─ StoresFragment.kt
│     │
│     ├─ MainFragment.kt
│     ├─ MainPagerAdapter.kt
│     └─ MainViewModel.kt
│
├─ utils
│  ├─ CameraActivity.kt
│  ├─ LoginActivity.kt
│  ├─ MainActivity.kt
│  ├─ PantryApplication.kt
│  └─ SignupActivity.kt
```
## Reference:
- Retrofit for API requests and responses:  
  https://stackoverflow.com/questions/72535622/how-to-post-and-get-that-data-from-a-web-api-retrofit-kotlin-android
- Firebase Cloud Functions – get started:  
  https://firebase.google.com/docs/functions/get-started?utm_source=chatgpt.com
- Google Cloud Document AI – set up the API:  
  https://docs.cloud.google.com/document-ai/docs/setup?utm_source=chatgpt.com
- Google Cloud AI blog – use Cloud AI tools to read and classify receipts:  
  https://cloud.google.com/blog/products/application-modernization/use-cloud-ai-tools-to-read-and-classify-your-receipts/?utm_source=chatgpt.com
- Login page (Firebase Auth, Android) – YouTube tutorial:  
  https://www.youtube.com/watch?v=idbxxkF1l6k
- Google sign-in – YouTube tutorial:  
  https://www.youtube.com/watch?v=_318sOlkJBQ
- Firestore database (general tutorials and repository pattern):  
  - https://www.youtube.com/watch?v=GEb62UipZi0  
  - https://stackoverflow.com/questions/49317300/android-repository-pattern-for-firestore  
  - https://www.youtube.com/watch?v=DWIGAkYkpg8
- OkHttp HTTP client:  
  - https://www.youtube.com/watch?v=IOTj29_e7A4  
  - https://www.vogella.com/tutorials/JavaLibrary-OkHttp/article.html
- CameraX overview (Android):  
  https://developer.android.com/media/camera/camerax
- CameraX ImageCapture – take a photo:  
  https://developer.android.com/media/camera/camerax/take-photo
- Adapter + RecyclerView:  
  - Android official RecyclerView guide: https://developer.android.com/develop/ui/views/layout/recyclerview  
  - Firebase + RecyclerView example (Medium): https://medium.com/quick-code/display-data-from-firebase-firestore-in-android-recyclerview-db39f8c7d6b  
  - YouTube RecyclerView tutorial: https://www.youtube.com/watch?v=2dxGygny3oE1
- Runtime permissions in Android:  
  - Class code (course materials)  
- Google Generative AI REST API reference:  
  https://ai.google.dev/api/rest/v1beta/models/generateContent
- Advanced coroutines in Android:  
  https://developer.android.com/kotlin/coroutines/coroutines-adv
- Coroutines + Flow / Firestore (YouTube tutorial):  
  https://youtu.be/uxcgNttbdZs?si=eKmSt4BnEIjbnC8-
- Firestore – add and manage data:  
  https://firebase.google.com/docs/firestore/manage-data/add-data
- Navigation architecture – Android Navigation Component:  
  https://developer.android.com/guide/navigation
- ViewPager2 with multiple fragments (screen-slide guide):  
  https://developer.android.com/develop/ui/views/animations/screen-slide-2
- CameraX for barcode scanning with ML Kit – Barcode Scanning on Android:  
  https://developers.google.com/ml-kit/vision/barcode-scanning/android
- Image rotation / EXIF orientation – Glide TransformationUtils:  
  https://bumptech.github.io/glide/javadocs/4140/library/com.bumptech.glide.load.resource.bitmap/-transformation-utils/rotate-image-exif.html
- AppBar / Toolbar with fragments (Fragment app bar guide):  
  https://developer.android.com/guide/fragments/appbar
- Fragment lifecycle and back stack handling:  
  https://developer.android.com/guide/fragments/lifecycle
- Maps SDK for Android – overview:  
  https://developers.google.com/maps/documentation/android-sdk/overview
- Firebase Firestore Quickstart – getting started with Firestore on Android:  
  https://firebase.google.com/docs/firestore/quickstart
- Firebase Firestore – Get data:  
  https://firebase.google.com/docs/firestore/query-data/get-data
- Firebase Firestore – Add and manage data:  
  https://firebase.google.com/docs/firestore/manage-data/add-data
- Firebase Firestore – Listen for real-time updates:  
  https://firebase.google.com/docs/firestore/query-data/listen
- RecyclerView – Android reference:  
  https://developer.android.com/reference/kotlin/androidx/recyclerview/widget/RecyclerView
- BottomSheetDialogFragment – Material Components reference:  
  https://developer.android.com/reference/com/google/android/material/bottomsheet/BottomSheetDialogFragment
- Google Generative AI REST API reference:  
  https://ai.google.dev/api/rest/v1beta/models/generateContent
- Advanced coroutines in Android:  
  https://developer.android.com/kotlin/coroutines/coroutines-adv
- Coroutines + Flow with Firestore (YouTube):  
  https://youtu.be/uxcgNttbdZs?si=eKmSt4BnEIjbnC8-
  https://youtu.be/-2ckvIzs0nU
- Background Notifications (WorkManager)
  https://developer.android.com/codelabs/android-workmanager-java#0
  https://www.swiftorial.com/tutorials/mobile_development/android_development/workmanager/periodic_work
- Manual Entry UI (Date Pickers)
  https://www.geeksforgeeks.org/android/how-to-disable-previous-or-future-dates-in-datepicker-in-android/Save 
- Data Persistence
  https://developer.android.com/training/data-storage/shared-preferences
- Cloud Architecture (Firestore & Repository Pattern)
  https://stackoverflow.com/questions/72420242/firestore-live-update-using-kotlin-flow
  https://medium.com/@appdevinsights/repository-design-pattern-in-kotlin-1d1aeff1ad40
  
