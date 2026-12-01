# MathAI

Offline-first mathematics companion for Android and Wear OS, designed for phones and round smartwatch screens such as Galaxy Watch 8.

## Current modules
- **HANDWRITE** — touch-based ink capture on phone and watch. This initial version captures strokes; mathematical handwriting recognition (math OCR) is a planned next milestone and is not falsely presented as complete.
- **FORMULAS** — searchable formula reference with alphabetical sorting.
- **Math core** — offline typed-expression evaluator supporting +, -, *, /, powers, parentheses and sqrt(...).

## Project layout
- `:androidApp` — Android phone application.
- `:wearApp` — Wear OS watch application.
- `:math-core` — shared Kotlin math and formula library.

## Build
Requires JDK 17 and Android SDK 35. Open the project in Android Studio and sync Gradle. Build tasks:
- `:androidApp:assembleDebug`
- `:wearApp:assembleDebug`

## Roadmap
1. Add a dedicated math handwriting recognition model / OCR pipeline.
2. Add a horizontally and vertically scrollable long-expression ink canvas with stroke editing.
3. Add phone-watch synchronization and transfer of recognized expressions.
4. Expand the formula library and add structured step-by-step solving.

This is an early source scaffold. It has not yet been built or tested on physical devices. Recognition, synchronization and APK packaging are not implemented yet.
