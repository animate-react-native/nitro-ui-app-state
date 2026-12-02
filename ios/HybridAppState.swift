internal import NitroModules
internal import UIKit

/// Whether the app is in front, and a call to JavaScript each time that changes.
final class HybridAppState: HybridAppStateSpec {
  /// The newest one made: the only one that calls JavaScript. A reloaded bundle makes a
  /// new one, and the last bundle's stops here, without its JavaScript doing anything.
  private static weak var current: HybridAppState?

  private var onChange: (any Callback<AppStateStatus, Void>)?
  private var observers: [NSObjectProtocol] = []
  private var last: AppStateStatus?

  override init() throws {
    try super.init()
    Self.current?.dispose()
    Self.current = self
  }

  var currentState: AppStateStatus { Self.read() }

  func setOnChange(onChange: (any Callback<AppStateStatus, Void>)?) throws {
    stop()
    guard let onChange, Self.current === self else { return }
    self.onChange = onChange
    last = Self.read()
    let names: [(NSNotification.Name, AppStateStatus)] = [
      (UIApplication.didBecomeActiveNotification, .active),
      (UIApplication.willResignActiveNotification, .inactive),
      (UIApplication.didEnterBackgroundNotification, .background),
      (UIApplication.willEnterForegroundNotification, .inactive),
    ]
    for (name, state) in names {
      observers.append(
        NotificationCenter.default.addObserver(forName: name, object: nil, queue: .main) { [weak self] _ in
          self?.changed(to: state)
        })
    }
  }

  func dispose() {
    stop()
  }

  deinit {
    observers.forEach(NotificationCenter.default.removeObserver)
  }

  private func stop() {
    observers.forEach(NotificationCenter.default.removeObserver)
    observers = []
    onChange = nil
  }

  private func changed(to state: AppStateStatus) {
    guard state != last, let onChange else { return }
    last = state
    try? onChange.callSync(state)
  }

  private static func read() -> AppStateStatus {
    switch UIApplication.shared.applicationState {
    case .active: return .active
    case .inactive: return .inactive
    case .background: return .background
    @unknown default: return .active
    }
  }
}
