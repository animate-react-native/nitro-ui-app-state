<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/animate-react-native/nitro-ui-app-state/main/docs/banner-dark.png">
  <img alt="nitro-ui-app-state" src="https://raw.githubusercontent.com/animate-react-native/nitro-ui-app-state/main/docs/banner.png">
</picture>

# nitro-ui-app-state

`AppState` for [NitroUI](https://github.com/margelo/nitro-ui) apps: whether the app is in
front, and a call each time that changes. It has React Native's shape, so code written for
that ports over unchanged.

Built against React Nitro 0.0.1-alpha.17 (NitroUI's name before it was open source). iOS
and Android.

## Install

```sh
bun add nitro-ui-app-state
```

`bun install` runs `react-nitro prepare`, which finds the module by its `nitro.json`,
generates its bindings and links it into both native projects; there's nothing to add by
hand. Then build the app again (`bun run ios`, `bun run android`).

## Use it

```ts
import { AppState } from 'nitro-ui-app-state'

AppState.currentState // 'active' | 'inactive' | 'background'

const subscription = AppState.addEventListener('change', (state) => {
  if (state === 'active') refresh()
})
subscription.remove()
```

In a component:

```tsx
import { useAppState } from 'nitro-ui-app-state'

function Player() {
  const state = useAppState() // re-renders when it changes
  // …
}
```

## API

### `AppState.currentState`

The state as of now.

| State | What it means |
| --- | --- |
| `active` | In front and taking touches. |
| `inactive` | In front but not taking touches: the app switcher, a system alert, Control Centre. iOS only. |
| `background` | Out of sight. |

### `AppState.addEventListener('change', listener)`

Calls `listener` with each new state. Returns a subscription; `remove()` on it stops the
calls.

### `useAppState()`

The state now, re-rendering the component when it changes.

## What each platform reports

| | Leaving | Coming back |
| --- | --- | --- |
| iOS | `inactive`, `background` | `inactive`, `active` |
| Android | `background` | `active` |

- **iOS** follows `UIApplication`'s notifications.
- **Android** follows the Activity's lifecycle: `active` once resumed, `background` once
  stopped. A pause alone (a dialog over the app, split screen) isn't reported. A debug
  build starts JavaScript before the Activity is attached, so `currentState` can read
  `background` for a moment at launch; `active` follows as a change.

## Reloads

Nothing to clean up by hand in development. The native side holds one function per bundle,
and the JavaScript side shares it out to its listeners. A reload makes a new native object,
which takes over; the last bundle's is stopped, so no listener of the old bundle is called.

Within one run, a component's own listener still wants its `remove()` on unmount
(`useAppState` does that itself).

## How it works

- **iOS:** observers on `didBecomeActive`, `willResignActive`, `didEnterBackground` and
  `willEnterForeground`, removed when the object goes.
- **Android:** a lifecycle observer on the Activity, through the renderer's `AndroidHost`.
  The Activity resumes before the JavaScript runtime does, so the call waits for the runtime
  (`RuntimeResources.whenActive`). That helper is the renderer's own and is `internal`
  there; it's reachable because modules are compiled with the renderer, and a later NitroUI
  may move it.

## What it doesn't do

- **`memoryWarning`, `focus` and `blur` events.** Only `change`.
- **`inactive` on Android.**
- **Incoming links.** That's `Linking`, which this isn't.

## Used in

[NitroMovies](https://github.com/catalinmiron/NitroMoviews), where it was written.

## Tested

On iOS 26.5 and iOS 27 simulators and an Android 15 emulator, in debug builds of
NitroMovies: leaving and coming back on both, and a reload on iOS. A reload on Android is
handled the same way and wasn't run.

## License

MIT
