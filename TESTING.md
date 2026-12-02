# Core feature testing

Layout, screenshot, animation, and other UI tests are paused. The current strategy
combines local unit tests with functional checks on a device. Passing unit tests
does not prove that Android dispatched a gesture or that another app handled it.

## Automated checks

Run `./gradlew :app:testDebugUnitTest :app:lintDebug` before release.

- `CoreInteractionTest`: tap coordinate limits, long-tap versus drag movement
  threshold, quick-action regions and boundary buffer, exclusion precedence,
  keyboard visibility rules, disabled triggers, and screen-off visibility.
- `TriggerHeightTest`: trigger height constraints across display densities.
- `PointerSmoothingTest`: pointer movement and smoothing.

These exercise decisions used by the accessibility service. Gesture dispatch,
callback sequencing, action execution, app detection, and text selection still
require the device checks below. No coverage percentage is enforced.

## Device release gate

Enable the accessibility service. Use a tappable target with a counter, a
draggable item with a visible destination, and editable and selectable read-only
text. Record device, Android version, keyboard/version, app/version, result, and
any reproduction steps. Mark untested cases explicitly; saved UI reports are not
evidence for this gate.

| Feature | Check | Expected result |
| --- | --- | --- |
| Cursor tap | Aim at a target and release; repeat rapidly and near screen edges. Release back inside the trigger. | One target activation per intended tap; release inside the trigger only dismisses the cursor; no stray edge tap. |
| Long tap | Hold still for the configured delay, then release. Repeat with small movement and movement before the delay. | Target receives a long press only after arming; small movement remains a hold; movement before the delay postpones arming. |
| Drag and drop | Arm a long tap, move beyond 10 pixels horizontally and vertically, then release over a destination. Include curved cursor movement and a path returning to its start. | Item reaches the destination along a straight line from the armed point and releases once. Returning to the start acts as a long press. In Google Keep, reorder notes; verify that the list does not scroll instead. |
| Text selection | Long tap a word, then drag each selection handle with both straight and curved cursor movement; copy and paste the selection. Repeat in editable and read-only text. | Correct word and range selected along the straight route from start to end; clipboard contains the selected text. |
| Quick actions | Exercise all four corners, boundary-crossing mode on and off, and linger outside the boundary. Test no action, a system action, app launch, brightness, and volume. | Correct configured action; at most one execution per interaction; no action inside the boundary buffer; no action when disabled. |
| Exclusions | Enter an excluded app, switch to an allowed app (including Cursorchik), then remove the exclusion and repeat. Switch apps during an active cursor gesture or pending long press. Disable manually before switching into and out of an excluded app. Restart the service and repeat. | Entering an excluded app disables triggers and clears the active cursor interaction. Returning to an allowed app restores triggers with the normal enable animation, once per transition. Disabled interactions do not send taps, quick actions, or delayed drag continuations. A manual disable stays disabled; saved exclusions survive restart. |
| Always-on display and unlock | Enable triggers in an allowed app, lock the device, wait for AOD, then wake and unlock. Repeat with an excluded app open and with triggers manually disabled. | No triggers on AOD. Waking restores eligible triggers without the enable animation. Excluded apps and manual disable still suppress triggers; leaving an excluded app still uses the enable animation. |
| Keyboard compatibility | Confirm the switch state before each run. Tap an editable field to open the software keyboard with compatibility off, then on. Type, move the cursor, select text, and dismiss the keyboard with Back. Repeat in an excluded app. | Off: triggers hide while keyboard is open and return after dismissal. On: triggers remain usable without blocking typing. Exclusions always win. |
| Live pointer appearance | Keep the pointer visible in multi-tap mode, then change its shape and toggle inverted colors. Repeat with the timer disabled and while counting down. | The visible pointer updates immediately without recreating the pointer, moving it, or restarting the countdown. |
| Multi-tap inactivity timer | Set the timer to 1, 5, and 10 seconds; tap, long tap, and drag, then wait. Touch again before expiry and hold beyond the timeout. Set 0 and wait more than 10 seconds. Restart the app to check persistence. Check the cursor fade with both pointer shapes, inverted colors, and minimum/maximum pointer sizes. | Pointer and full-screen touch layer disappear after the selected idle duration. A new touch cancels the countdown; each completed action starts a fresh countdown. Holds and drags are not interrupted. At 0, no automatic dismissal occurs. Saved duration survives restart. The cursor fades evenly from full opacity to transparent over the selected duration, returns to full opacity on touch, and stays fully opaque at 0. |
| Interruption | Cancel an active interaction, rotate, turn the screen off/on, and disable/re-enable the service. | No unintended tap/action, stuck hold, cursor overlay, or delayed long press; next interaction works. |

Run the gate on the minimum supported Android version (API 30) and the current
target version (API 37). Use a physical device for final gesture checks. Include
portrait/landscape, both trigger sides, gesture navigation, Gboard and a second
available keyboard, and at least two target apps for text selection.

Also verify that timer expiry never flashes the cursor back to full opacity,
and that the next interaction shows a fully visible cursor.

## Known risks to investigate

- Verify cancellation cannot activate a target or quick action.
- A stationary continuing stroke can complete immediately after touch-down.
  Enforce real elapsed hold time before movement; callback completion alone is
  insufficient. Verify note reordering on the build you intend to release.
- Drag movement now ends the continued stroke in the same dispatch. Verify
  interruption during the initial hold and the remaining device matrix.
- Drags always begin with a long press. Verify icons and existing selection
  handles across apps. The released gesture moves in a straight line between
  its start and end points in a fixed 500 ms, regardless of distance or time
  spent positioning the cursor.
- Verify that opening and dismissing the keyboard updates the triggers even
  when the focused app stays the same, including when an editor opens the
  keyboard automatically.

Record device results for the build you intend to release.
