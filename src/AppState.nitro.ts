import { Android, iOS, type HybridObject } from 'nitro-core'

export * from '#nitro/AppState'

/**
 * `active`: in front and taking touches. `inactive`: in front but not taking them (the app
 * switcher, a system alert, Control Centre; iOS only). `background`: out of sight.
 */
export type AppStateStatus = 'active' | 'inactive' | 'background'

/** Whether the app is in front, as the system reports it, and a call each time that changes. */
@iOS({ language: 'swift', implementation: { className: 'HybridAppState' } })
@Android({ language: 'kotlin', implementation: { className: 'HybridAppState' } })
export declare class AppState extends HybridObject {
  public constructor()
  readonly currentState: AppStateStatus
  /**
   * The one function called with each new state; none to stop. The newest object made is
   * the only one called, so a reloaded bundle's takes over from the last one's.
   */
  setOnChange(onChange?: (state: AppStateStatus) => void): void
}
