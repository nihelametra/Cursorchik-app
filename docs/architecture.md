# Architecture

Cursorchik has one Android application module. Packages separate responsibilities
without adding a dependency-injection framework or changing Android component
names, navigation, layouts, resources, or persisted preference names.

## Responsibilities

| Location | Responsibility |
| --- | --- |
| Root activities | Android entrypoints, lifecycle, permission returns, and simple screens |
| `ui/home` | Home screen composition |
| `ui/settings` | Settings navigation, pages, action picker, and controls |
| `ui/components` | Shared layout, styling, drawing, and modifiers |
| `ui/tutorial`, `ui/theme` | Tutorial animation and theme |
| `settings/SettingsKeys` | Stable preference names and value types |
| `settings/SettingsState` | Shared live settings values observed by Compose and the service |
| `settings/SettingsRepository` | The single DataStore instance, loading, and persistence |
| `actions/ActionIds` | Stable custom action identifiers stored in preferences |
| `interaction` | Android-independent geometry, visibility rules, drag traces, session tokens, and smoothing |
| `service/ServiceSignals` | Process-local connection, preview, and refresh signals |
| `service/SyncRenderer` | Frame callback scheduling, started and stopped by the service |
| `service/overlay/ControlOverlays` | Brightness/volume controls and their message/progress views |
| `platform` | Android display metrics access |

## Accessibility service ownership

`Cursorchik` remains the accessibility service. It owns its coroutine job, main
handler, receiver, WindowManager, trigger and pointer views, animations, gesture
callbacks, and interaction state. Collaborators receive the service context;
none stores a static reference to the service or outlives it intentionally.

The service keeps the touch-event sequence and gesture dispatch together. In
particular, a completed continuing stroke does not prove that the real hold time
has elapsed. The elapsed-time delay, generation checks, continuation, and final
release must remain in the same sequence. Cancellation and rejected dispatch
must still call their existing completion paths.

`ControlOverlays` is created after the WindowManager is ready. It uses the same
service context, window parameters, animation durations, value conversions, and
touch handling as the original code. Pointer/trigger rendering remains in the
service because it is closely connected to interaction and timer state.

## Settings and coordination

`SettingsState` contains live mutable values, including the persisted trigger
switch. `SettingsRepository` loads them in the existing order and writes the
existing DataStore file, `app_settings`. Preference keys, defaults, custom action
IDs, and numeric units are compatibility contracts.

UI-originated writes that already use screen scopes retain those scopes.
Slider completion and exclusions writes use repository-owned asynchronous writes
with application context so navigation cannot strand an Activity reference.
Application-lifetime toggles use the repository's supervised scope and
application context. This replaces the unowned global coroutine used by the
trigger toggle. Main activity loading uses its lifecycle scope.

`ServiceSignals` retains the existing StateFlow signal semantics. These are
in-process coordination, not persisted settings. The service owns connection
status; settings lifecycle owns preview visibility. `SettingsUiState` only holds
the pending brightness permission return information.

## Verification

Run unit tests, lint, and the debug build after structural changes. Tests under
`interaction` protect strict screen boundaries, movement thresholds, quick-action
regions, visibility precedence, drag replay, session invalidation, trigger
height, and pointer damping. UI function bodies were moved with their existing
values and animation specifications.

Automated checks cannot validate accessibility delivery, visual parity, system
permission returns, or lifecycle behavior on a device. Before merging, check
rapid taps, long presses, drag/drop, text selection, quick actions (including
brightness/volume and app launch), multi-tap timeout/fade, exclusions, keyboard
visibility, rotation, screen off/on, and service disable/re-enable. Use physical
devices for final gesture validation. Do not treat an emulator launch as this gate.
