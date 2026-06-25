# Technical Specification: Health Manager (Obsidian Vitality)

## 1. Project Overview
Health Manager is an Android application built with Jetpack Compose, integrating with Health Connect to aggregate, visualize, and analyze health metrics using AI. This document serves as the ground truth for styling, architectural boundaries, and UI implementation.

## 2. Architectural Blueprint (Clean Architecture)
The project utilizes a single-module Gradle structure (`:app`) with strict layer separation via package boundaries.

### Layer Definitions
- **Presentation Layer (`presentation/`)**: Contains Compose Screens, ViewModels, and UI Components.
  - *Dependency*: Depends on `domain/`.
  - *Constraint*: No direct access to `data/` except for `HealthConnectDataSource` SDK checks.
- **Domain Layer (`domain/`)**: Pure Kotlin. Contains Business Models, Use Case interfaces, and Analytics logic.
  - *Constraint*: Zero dependencies on Android framework or other layers.
- **Data Layer (`data/`)**: Implements Domain interfaces. Handles Room DB, Health Connect API, and AI Provider orchestration.
  - *Dependency*: Depends on `domain/`.

### Localization Strategy
- **Ground Truth**: All UI strings must be sourced from `strings.xml`. 
- **Hardcoded Strings**: Strictly prohibited in `@Composable` functions or `ViewModel` logic.
- **Formatting**: Use string templates (e.g., `<string name="steps_count">%1$d pasos</string>`) for dynamic data.

## 3. Design System: Obsidian Vitality

### 3.1 Color Tokens (Dark Mode Primary)
| Token | Hex Value | Usage |
| :--- | :--- | :--- |
| `surface_primary` | `#13131B` | App background, scaffold background |
| `surface_container` | `#1B1B23` | Card backgrounds, list item containers |
| `on_surface` | `#FFFFFF` | Primary text, high emphasis |
| `on_surface_variant` | `#A0A0A8` | Secondary text, low emphasis captions |
| `accent_steps` | `#2F65EB` | Step count cards, step chart bars |
| `accent_weight` | `#10B981` | Weight tracking cards, green indicators |
| `accent_sleep` | `#6366F1` | Sleep analysis cards, indigo/purple bars |
| `accent_heart_rate`| `#EF4444` | Heart rate cards, red alert/graph lines |
| `accent_calories` | `#F59E0B` | Calorie tracking, burnt orange |
| `accent_exercise` | `#EC4899` | Workout sessions, magenta/pink |
| `ai_primary` | `#6366F1` | AI Action buttons, FABs, AI-generated highlights |

### 3.2 Typography (Hanken Grotesk)
- **Display Large**: 32sp, Bold (Metric "Big Numbers")
- **Headline Medium**: 20sp, SemiBold (Section titles, Screen headers)
- **Body Large**: 16sp, Regular (Standard list items)
- **Label Small**: 12sp, Medium (Category labels, chart axis labels)

### 3.3 Shape & Elevation
- **Card Roundness**: `8dp` (Material3 `extraSmall` or `small` shape)
- **Elevation**: Flat design preferred; use `surface_container` color shifts instead of shadows for depth.

## 4. UI Component Specifications

### 4.1 Metric Cards (Dashboard)
- **Layout**: 2-column grid.
- **Header**: `Label Small` (Uppercase/Title case), `on_surface_variant`.
- **Primary Value**: `Display Large`, `on_surface`.
- **Subtext**: `Body Small`, `on_surface_variant`.
- **Background**: Specific `accent_*` color for high-visibility metrics OR `surface_container` with colored icons.

### 4.2 Data Visualization (Charts)
- **Steps**: Vertical Bar Chart using `accent_steps`.
- **Sleep**: Stacked Horizontal Bar (Fases del Sueño) using a gradient of `accent_sleep` variants.
- **Heart Rate**: Line Chart using `accent_heart_rate` with a shaded area under the curve (low alpha).

### 4.3 AI Integration UI
- **Element**: Floating Action Button (FAB) or prominent primary button.
- **Icon**: `Stars` (AI branding).
- **Styling**: Solid `ai_primary` or linear gradient (Indigo to Violet).

## 5. Data Flow & State Management
- **Persistence**: Room DB acts as the Single Source of Truth (SSOT).
- **State**: ViewModels expose `StateFlow<UiState>` collected from Domain Use Cases.
- **Sync**: `WorkManager` triggers `SyncWorker` for periodic Health Connect ingestion.
