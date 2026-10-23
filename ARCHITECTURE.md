# Galleria architecture rules

Galleria uses a feature-first presentation layer over a clean domain/data core.

## Dependency direction

```text
feature / core UI  ->  domain  <-  data
        core DI/navigation may assemble all layers
```

- `domain/model` contains app-facing models and must not know about data-source implementations.
- `domain/repository` contains interfaces only.
- `domain/usecase` contains one focused operation per class and depends only on domain contracts.
- `data/datasource` contains Android, MediaStore, filesystem, SharedPreferences, and other persistence details.
- `data/mapper` converts data records into domain models.
- `data/repository` implements domain repository interfaces and coordinates data sources and mappers.
- `feature/<name>` owns that feature's screens, UI state, events, ViewModels, factories, and feature-only components.
- `core/ui` contains only reusable UI components and design-system behavior; it must not call data sources directly.
- `core/navigation` owns route composition and navigation callbacks.
- `core/di` is the composition root. Concrete data implementations are created there and exposed through domain use cases/repositories.
- `widget` is Android entry-point code only; reusable widget state belongs in data/domain layers.

## Presentation rules

- Composables render state and emit callbacks; they do not query MediaStore, SharedPreferences, StatFs, or files directly.
- ViewModels launch work in `viewModelScope`, expose immutable `StateFlow` UI state, and call use cases rather than implementations.
- Screens use feature ViewModels and shared components; shared components receive state/callbacks instead of resolving repositories themselves, except for the shared local-profile observer already owned by the app composition root.
- Android intents and permission requests stay at the platform boundary (`core` or an explicit feature entry point), never in domain code.
- Theme tokens and logo resources are source-of-truth assets. Do not replace, regenerate, or recolor them as part of structural refactors.

## Data rules

- MediaStore and filesystem reads run off the main thread.
- Observable data sources own lifecycle cleanup and debounce external change notifications.
- Data records remain data-layer types; they do not leak into UI or domain APIs.
- Repository APIs return domain models and `Flow`/suspending operations as appropriate.

## Safe change checklist

1. Add or update a domain contract/model first.
2. Implement the data source/mapper/repository behind that contract.
3. Expose the use case through `AppContainer`.
4. Consume it from a feature ViewModel.
5. Keep the Composable focused on rendering and user events.
6. Add or update unit tests, then run unit and emulator tests.

