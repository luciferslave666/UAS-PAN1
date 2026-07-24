# 📱 CatatDuit — App Blueprint & AI Coding Rules

> **Version:** 1.2 (Corrected & Consolidated)
> **App Name:** CatatDuit — Manajemen Keuangan dengan Scan Struk
> **Course:** Tugas Besar Pemrograman Android
> **Package name:** `com.catatDuit.app`
> **Platform:** Android Native — **Java only** (NO Kotlin)
> **UI:** XML Layouts + Material Components (Material 3) — NO Jetpack Compose
> **Min SDK:** 24 · **Compile / Target SDK:** 36
> **Build system:** Gradle **Kotlin DSL** (`build.gradle.kts`)
> **Data & Services:** Room DB (local, source of truth) · Firebase Auth + Firestore (sync/backup) · Cloudinary (image storage, free tier) · Google ML Kit (on-device OCR)
> **UI Theme:** "Fiscal Growth / CashApp Green" — cream background + deep emerald accent
> **Deployment Goal:** 100% free-tier friendly

---

## 🛑 AI AGENT SYSTEM RULES (DO NOT DEVIATE)

When generating, refactoring, or extending code in this project, the AI **MUST** follow these rules:

1. **Language & Framework**
   - MUST write all Android source code in **Java** (`.java`). Do **NOT** output Kotlin (`.kt`).
   - MUST build UI with **XML** layouts + drawables (`res/layout`, `res/drawable`). Do **NOT** use Jetpack Compose.
   - Package for all classes: `com.catatDuit.app` (keep this exact casing everywhere).
2. **Architecture**
   - MUST enforce **MVVM** (Model–View–ViewModel) + **Repository pattern**.
   - Activities/Fragments only render UI and observe `LiveData`. No business logic or DB calls inside them.
   - Background work uses `ExecutorService` (Room) / `WorkManager` (sync). Never touch the DB on the main thread.
3. **UI/UX Consistency (CRITICAL — this is our #1 pain point)**
   - MUST use ONLY the color/type/shape tokens defined in the Design System below. **Never hardcode a hex color inside a layout** — always reference `@color/...`.
   - Cards MUST be `MaterialCardView` with `cardCornerRadius` 20–24dp, `cardElevation=0dp`, `strokeWidth=0dp`.
   - Reusable UI (transaction row, primary button, category chip) MUST be a single shared layout (`item_*.xml` / `<include>`), never copy-pasted per screen.
4. **Database & Free-Tier Safeguard**
   - **Local-first:** Room DB is the single source of truth. The UI always reads from Room.
   - All Firebase/Cloudinary reads/writes MUST be batched, debounced, or on-demand — never per-keystroke.
5. **Incremental delivery**
   - Build ONE feature at a time, test on device, then `git commit` before starting the next.
   - Do not scaffold the whole app in one shot. Follow the Build Roadmap at the bottom.

---

## 🎨 Design System & Color Palette

> **Single source of truth.** These tokens supersede any earlier palette. If a color is needed that is not listed here, add it here first, then use it.

```xml
<!-- res/values/colors.xml -->
<resources>
    <color name="bg_main">#F3F5EE</color>         <!-- Off-white / cream app background -->
    <color name="header_green">#1B4323</color>    <!-- Deep emerald: header/hero + primary actions -->
    <color name="primary_green">#2E7D32</color>   <!-- Accent: active buttons, selected tabs, highlights -->
    <color name="card_bg">#FFFFFF</color>         <!-- Pure white floating cards -->
    <color name="text_primary">#1C1C1C</color>    <!-- Dark charcoal for main text -->
    <color name="text_secondary">#7A7A7A</color>  <!-- Muted gray for subtitles/metadata -->
    <color name="pill_inactive">#E5E8DD</color>   <!-- Inactive tab / toggle background -->
    <color name="on_dark">#FFFFFF</color>         <!-- Text/icons on emerald surfaces -->
    <color name="income_green">#2E7D32</color>    <!-- Positive amounts / income -->
    <color name="expense_red">#BA1A1A</color>     <!-- Negative amounts / expense -->
</resources>
```

### Theme (Material 3)

```xml
<!-- res/values/themes.xml -->
<resources xmlns:tools="http://schemas.android.com/tools">
    <style name="Theme.CatatDuit" parent="Theme.Material3.Light.NoActionBar">
        <item name="colorPrimary">@color/header_green</item>
        <item name="colorOnPrimary">@color/on_dark</item>
        <item name="colorSecondary">@color/primary_green</item>
        <item name="android:colorBackground">@color/bg_main</item>
        <item name="colorSurface">@color/card_bg</item>
        <item name="colorOnSurface">@color/text_primary</item>
        <item name="colorError">@color/expense_red</item>
        <item name="android:statusBarColor">@color/header_green</item>
    </style>
</resources>
```

### Key UI Guidelines

- **Header (curved):** top area uses `@color/header_green` with rounded bottom corners via a shape drawable (`shape_header_bottom_rounded.xml`) or a `MaterialCardView` with only bottom corners rounded.
- **Card component:** `com.google.android.material.card.MaterialCardView`, `app:cardElevation="0dp"`, `app:strokeWidth="0dp"`, `app:cardCornerRadius="20dp"`.
- **Segmented control:** use `MaterialButtonToggleGroup` (pill shape) for choices like *Pemasukan / Pengeluaran*.
- **Bottom navigation (floating):** a floating `MaterialCardView` with `@color/header_green` background and a bright capsule indicator behind the active tab.
- **Typography:** font **Work Sans**; monetary values bold in `@color/text_primary`, Rupiah format (e.g. `Rp 5.440.000`). Corner radii: cards 20dp, buttons/pills = full (`50%`).

---

## 📱 Views & Navigation Architecture

```text
[ AuthActivity ]  -> Login / Register (minimalist green concept)
        |
        v
[ MainActivity ]  (hosts fragments + floating bottom nav)
   ├── (Tab 1) DashboardFragment       -> emerald header card, saldo summary, quick actions (Tambah / Scan)
   ├── (Tab 2) TransactionsFragment    -> filterable list, category badges, search
   ├── (Tab 3) AnalyticsFragment       -> MPAndroidChart (pie + bar, green palette)
   ├── (Tab 4) CategoriesFragment      -> category list with custom icons
   └── (Tab 5) ProfileSettingsFragment -> sync status, security PIN, currency settings

   ├── [ AddTransactionBottomSheet ]   -> slide-up form for manual entry
   └── [ ReceiptScannerActivity ]      -> CameraX live view + ML Kit OCR
```

> Use **Navigation Component** (nav graph XML) + `BottomNavigationView` to host Tabs 1–5.

---

## 🗃️ Data Model — Room Entity `Transaksi`

| Field | Type (Java) | Notes |
|---|---|---|
| id | `int` (PK, autoGenerate) | unique id |
| jumlah | `double` | nominal |
| tipe | `String` | "pemasukan" / "pengeluaran" |
| kategori | `String` | Makan, Transport, Belanja, ... |
| catatan | `String` (nullable) | optional note |
| fotoStrukUrl | `String` (nullable) | local path or Cloudinary URL |
| latitude | `Double` (nullable) | GPS |
| longitude | `Double` (nullable) | GPS |
| namaLokasi | `String` (nullable) | place name |
| tanggal | `long` | epoch millis |
| userId | `String` | owner id (for Firestore sync) |
| synced | `boolean` | false until backed up to Firestore |

---

## ⚡ Feature Matrix

1. **Core Financial Management (MVP):** CRUD transaksi, kalkulasi saldo otomatis, sistem kategori, filter & search.
2. **Smart OCR Receipt Scanning:** CameraX capture, **on-device** ML Kit text recognition, optional Cloudinary upload (compressed ≤ 800px), auto-fill form dari hasil OCR.
3. **Cloud Sync & Backup:** Firebase Auth (email/password), offline-first Firestore sync via `WorkManager`.
4. **Visual Analytics:** MPAndroidChart dengan palet hijau.

---

## 💡 Free-Tier Optimization Rules

1. **Cloudinary:** compress images to ≤ 800px longest side (JPEG ~80KB) before upload. Consider storing struk locally first and uploading only when needed.
2. **Firestore:** avoid real-time `addSnapshotListener` on large collections; use batched writes + manual/scheduled sync.
3. **ML Kit:** run OCR strictly on-device via `com.google.mlkit:text-recognition` (no cloud OCR cost).

---

## 🧭 Naming & Consistency Conventions

- Layout files: `activity_*.xml`, `fragment_*.xml`, `item_*.xml`, `bottomsheet_*.xml`.
- Java classes: `*Activity`, `*Fragment`, `*ViewModel`, `*Repository`, `*Dao`, `*Adapter`.
- Resource ids: `snake_case` prefixed by widget type (e.g. `btn_add`, `tv_saldo`, `rv_transaksi`).
- One reusable component per repeated UI element (no copy-paste layouts).

---

## 🧱 Key Dependencies (Kotlin DSL — `app/build.gradle.kts`)

```kotlin
dependencies {
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.navigation:navigation-fragment:2.8.1")
    implementation("androidx.navigation:navigation-ui:2.8.1")

    // Room (Java uses annotationProcessor, not kapt)
    implementation("androidx.room:room-runtime:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1")

    // Lifecycle / LiveData / ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.8.6")
    implementation("androidx.lifecycle:lifecycle-livedata:2.8.6")

    // WorkManager (sync)
    implementation("androidx.work:work-runtime:2.9.1")

    // CameraX
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")

    // ML Kit on-device OCR
    implementation("com.google.mlkit:text-recognition:16.0.1")

    // Google Maps + location
    implementation("com.google.android.gms:play-services-maps:19.0.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Firebase (use the BoM)
    implementation(platform("com.google.firebase:firebase-bom:33.3.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")

    // Networking (REST widget) + Cloudinary
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.cloudinary:cloudinary-android:3.0.2")

    // Charts
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")
}
```

> Note: MPAndroidChart is hosted on JitPack — add `maven("https://jitpack.io")` to `settings.gradle.kts` repositories.

---

## 🚦 Build Roadmap (build + commit one stage at a time)

- [x] **Stage 0** — Project setup + theme (colors.xml, themes.xml) — *done when app runs on device with emerald status bar*
- [x] **Stage 1** — Room: `Transaksi` entity + DAO + Database + Repository
- [x] **Stage 2** — Firebase Auth (Login/Register) + session
- [x] **Stage 3** — Add & list transactions manually (local CRUD) + auto saldo
- [x] **Stage 4** — History filter (category/date) + search
- [x] **Stage 5** — CameraX capture + ML Kit OCR auto-fill
- [x] **Stage 6** — GPS location on transactions
- [x] **Stage 7** — Dashboard + charts (MPAndroidChart)
- [x] **Stage 8** — Maps expense view
- [x] **Stage 9** — REST widget (kurs/tips) via Retrofit
- [x] **Stage 10** — Firestore backup/sync via WorkManager (+ optional Cloudinary upload)
- [x] **Stage 11** — Polish UI, testing, screenshots for the report

### Definition of Done (per stage)
1. Compiles with no errors/warnings introduced.
2. Runs on the physical device and the feature works end-to-end.
3. Follows the Design System (no hardcoded colors, reusable components).
4. Committed to Git with a clear message.
