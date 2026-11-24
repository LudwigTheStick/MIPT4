# Užrašų Programėlė (MIPT 4 Praktinė Užduotis)

Moderni „Android“ užrašų valdymo aplikacija, sukurta naudojant **Kotlin**. Pagrindinis projekto tikslas – pademonstruoti skirtingus duomenų saugojimo mechanizmus „Android“ platformoje, saugyklų abstrakciją taikant **Repository** šabloną ir dvikryptę duomenų sinchronizaciją su konfliktų sprendimu.

---

## 📋 Pagrindinės savybės ir funkcijos

- **Dviguba saugyklų sistema (Dual Storage System)**:
  - **SQLite duomenų bazė (Pirminė)**: Įgyvendinta naudojant `SQLiteOpenHelper` (`NoteDatabaseHelper`), palaiko indeksuotas lenteles, CRUD operacijas ir sandorius (transactions).
  - **JSON failų saugykla (Antrinė)**: Įgyvendinta vidinėje įrenginio atmintyje (`notes.json`) naudojant Android `AtomicFile` mechanizmą, kuris apsaugo nuo duomenų korupcijos netikėtų klaidų ar aplikacijos nutraukimo metu.
- **Dinaminis saugyklos pasirinkimas**:
  - Įrankių juostoje (`Toolbar`) esantis išskleidžiamasis meniu (`Spinner`) leidžia realiuoju laiku perjungti aktyvią saugyklą.
  - Vartotojo pasirinkimas išsaugomas `SharedPreferences` terpėje ir atkuriamas kito paleidimo metu.
- **Dvikryptė duomenų sinchronizacija (Two-Way Synchronization)**:
  - Mygtuku sinchronizuojami SQLite ir JSON saugyklose esantys duomenys.
  - **Konfliktų sprendimo strategija („Last-Write-Wins“)**: Lyginant įrašus su tuo pačiu `ID`, prioritetas teikiamas vėlesniam atnaujinimo laikui (`updatedAt`).
  - Sinchronizacijos pabaigoje pateikiama ataskaita (`Toast`), kiek įrašų buvo pridėta ar atnaujinta abiejose saugyklose.
- **Pilnas užrašų valdymas (CRUD)**:
  - Naujų užrašų kūrimas su unikaliu identifikatoriumi (`UUID`).
  - Užrašų peržiūra dinamiškame sąraše (`RecyclerView` su `ListAdapter` ir `DiffUtil`).
  - Užrašų redagavimas ir atnaujinimo datos fiksavimas.
  - Trynimas su patvirtinimo dialogu (`AlertDialog`).
- **Validacija ir vartotojo patirtis (UX)**:
  - Įvesties tikrinimas realiuoju laiku (`TextInputLayout` su klaidų pranešimais).
  - Tuščio sąrašo būsenos atvaizdavimas (`tvEmptyNotes`).
  - Tvarkingas „Edge-to-Edge“ langų išdėstymas, „Material Design 3“ komponentai.
- **Daugiakalbystė (Localization)**:
  - Visiška lokalizacija į **lietuvių** (`values-lt`) ir **anglų** (`values`) kalbas.

---

## 🏛 Projekto architektūra

Projektas struktūrizuotas pagal švarios architektūros principus:

```
com.example.mipt4/
├── data/
│   ├── model/
│   │   └── Note.kt                  # Užrašo duomenų modelis (id, title, content, updatedAt)
│   ├── preferences/
│   │   └── StoragePreferences.kt    # SharedPreferences valdiklis (pasirinktai saugyklai įsiminti)
│   ├── repository/
│   │   ├── NoteRepository.kt        # Bendras saugyklos sąsajos (Interface) aprašas
│   │   ├── SqliteNoteRepository.kt  # SQLite realizacija
│   │   ├── JsonFileNoteRepository.kt# JSON failo realizacija per AtomicFile
│   │   └── StorageType.kt           # Enum: SQLITE, JSON_FILE
│   ├── sqlite/
│   │   └── NoteDatabaseHelper.kt    # SQLiteOpenHelper klasė lentelės struktūrai ir migracijai
│   └── sync/
│       └── SyncManager.kt           # Dvikryptės sinchronizacijos ir konfliktų sprendimo logika
├── ui/
│   └── NoteAdapter.kt               # RecyclerView ListAdapter su DiffUtil
├── MainActivity.kt                  # Pagrindinis užrašų sąrašo langas, saugyklos pasirinkimas, sinchronizacija
└── NoteEditActivity.kt              # Užrašo kūrimo / redagavimo / trynimo langas
```

### Duomenų modelis (`Note`)
```kotlin
data class Note(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
) : Serializable
```

---

## 🔄 Sinchronizacijos algoritmas

Sinchronizaciją valdo `SyncManager` klasė:
1. Nuskaitomi visi įrašai iš SQLite ir JSON failo.
2. Įrašai sugrupuojami pagal `id`.
3. Jeigu įrašas egzistuoja tik vienoje saugykloje – jis pridedamas į kitą.
4. Jeigu įrašas egzistuoja abiejose saugyklose:
   - Tikrinamas laiko antspaudas `updatedAt`.
   - Laimi vėliau redaguotas įrašas, kuris perrašo senesnę kopiją kitoje saugykloje.
5. Suvienodinti įrašai atomiškai išsaugomi abiejose saugyklose (`saveAll()`).
6. Grąžinamas `SyncResult` su atnaujinimų statistika.

---

## 🛠 Technologinis kaminas (Tech Stack)

- **Kalba**: Kotlin
- **Platforma**: Android (Min SDK: 24, Target/Compile SDK: 37)
- **Architektūriniai komponentai**:
  - `RecyclerView` + `ListAdapter` + `DiffUtil`
  - `Material Components` (MaterialToolbar, FloatingActionButton, TextInputLayout, TextInputEditText)
  - `AtomicFile` (saugiems failų įrašams)
  - `SQLiteOpenHelper` (duomenų bazei)
  - `SharedPreferences` (nustatymų išsaugojimui)
- **Testavimas**: JUnit 4, AndroidX Test, Espresso

---

## 🚀 Paleidimas ir kompiliavimas

### Reikalavimai
- **Android Studio** (Ladybug / Koala arba naujesnė versija)
- **JDK 11** arba **JDK 17**
- „Android“ emuliatorius arba fizinis įrenginys su Android 7.0 (API 24) ar naujesne versija

### Komandinės eilutės komandos

1. **Klonavimas / atidarymas**:
   ```bash
   git clone <repo-url>
   cd MIPT4
   ```

2. **Projekto surinkimas (Build)**:
   ```bash
   ./gradlew assembleDebug
   # arba Windows PowerShell:
   .\gradlew.bat assembleDebug
   ```

3. **Vienetinių testų paleidimas (Unit Tests)**:
   ```bash
   ./gradlew test
   # arba Windows PowerShell:
   .\gradlew.bat test
   ```

4. **Diegimas į įrenginį**:
   ```bash
   ./gradlew installDebug
   ```

---

## 🧪 Automatizuoti testai

Unit testai (`SyncManagerTest.kt`) tikrina esminę verslo logiką:
- `testTwoWaySync_mergesDisjointNotes` – tikrina, ar nesutampantys įrašai sėkmingai apjungiami tarp saugyklų.
- `testTwoWaySync_resolvesConflictByLatestTimestamp` – patikrina, ar kilus konfliktui pasirenkama vėliau redaguota užrašo versija.
- `testValidation_emptyInputs` – tikrina tuščių laukų atmetimo logiką.
