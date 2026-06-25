# Design & Architecture: Health Manager

Health Manager is an AI-powered health tracking application that integrates with Health Connect to provide a unified view of wellness data. The application follows **Clean Architecture** principles within a single Gradle module.

## 1. Visual Identity: Obsidian Vitality

The "Obsidian Vitality" design system is characterized by a high-contrast, data-centric aesthetic designed for clarity and professional utility.

### Color Palette
- **Primary Surface:** Deep Navy (`#13131b`) base for a focused, immersive experience.
- **Metric-Specific Accents:**
  - **Steps (Pasos):** Blue (`#2f65eb`)
  - **Weight (Peso):** Emerald Green
  - **Sleep (Sueño):** Deep Purple/Indigo
  - **Heart Rate (Frecuencia Cardíaca):** Alert Red
  - **Calories (Calorías):** Burnt Orange
  - **Exercise (Ejercicios):** Magenta/Pink
- **Typography:** **Hanken Grotesk** is used throughout for its modern, geometric clarity, ideal for dense data visualization.

### UI Patterns
- **Metric Cards:** Rounded containers (`ROUND_EIGHT`) with a "Big Number" hierarchy. Each card uses a category-specific background color with white text for maximum readability.
- **Data Visualization:** Charts use high-contrast lines and fills (e.g., coral for heart rate ranges, blue for step bars) against dark backgrounds.
- **AI Integration:** AI features are highlighted with a signature Star icon and consistent blue-to-purple gradient accents or solid primary buttons.

## 2. Technical Architecture

The app uses a **single Gradle module** (`:app`) with layers enforced by package boundaries and convention.

### Dependency Rule
```
presentation/ (Compose, ViewModels, UI) ──▶ domain/ (Models, Use Cases, Interfaces)
data/ (Room, Health Connect, Ktor, AI) ◀── domain/ (Pure Kotlin, no Android types)
```

- **Domain:** The core logic. Pure Kotlin. Depends on nothing.
- **Data:** Implements domain interfaces. Handles Room, Health Connect, and AI orchestration.
- **Presentation:** Compose UI and ViewModels. Depends on Domain for business logic and Data for SDK/Permission status checks.

### Package Layout
- `data/`: AI providers, Room database, Health Connect source, and Repository implementations.
- `domain/`: Analytics logic, HealthRecord models, and Use Cases.
- `presentation/`: Navigation, Compose screens, and ViewModels.

## 3. Data Flow
1. **Permission Gate:** `MainActivity` checks Health Connect SDK status before routing.
2. **Sync:** `SyncWorker` periodically pulls data from Health Connect into the local Room database.
3. **Display:** ViewModels expose Room-backed `Flow`s from Use Cases to the UI.
4. **AI Analysis:** The `Análisis de IA` FAB triggers a specialized use case that processes local health data through the AI routing layer to generate insights.