import { useSyncExternalStore } from 'react'
import { AppState as NativeAppState, type AppStateStatus } from './AppState.nitro'

export type { AppStateStatus }

const native = new NativeAppState()
const listeners = new Set<(state: AppStateStatus) => void>()

// One function on the native side, however many listen here. It goes with this bundle: a
// reload makes a new native object, which takes over, and this one is let go.
native.setOnChange((state) => {
  for (const listener of [...listeners]) listener(state)
})

export const AppState = {
  /** `active`, `inactive` (iOS) or `background`, as of now. */
  get currentState(): AppStateStatus {
    return native.currentState
  },
  /** Calls `listener` with each new state. As React Native's: `remove()` on what it returns stops it. */
  addEventListener(type: 'change', listener: (state: AppStateStatus) => void) {
    listeners.add(listener)
    return {
      remove() {
        listeners.delete(listener)
      },
    }
  },
}

const subscribe = (changed: () => void) => {
  const subscription = AppState.addEventListener('change', changed)
  return () => subscription.remove()
}
const read = () => AppState.currentState

/** The state now, re-rendering when it changes. */
export function useAppState(): AppStateStatus {
  return useSyncExternalStore(subscribe, read)
}
