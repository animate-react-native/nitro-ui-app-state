package com.margelo.nitro.appstate

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.margelo.nitro.core.Callback
import com.margelo.nitro.core.RuntimeResources
import com.margelo.nitro.core.callSync
import com.margelo.nitro.renderer.ActivityAttachment
import com.margelo.nitro.renderer.AndroidHost
import java.lang.ref.WeakReference

/**
 * Whether the app is in front, and a call to JavaScript each time that changes. Follows
 * the Activity's lifecycle: `active` once resumed, `background` once stopped. Android has
 * no `inactive`.
 */
class HybridAppState : HybridAppStateSpec(), ActivityAttachment, AutoCloseable {
  private var onChange: Callback<(state: AppStateStatus) -> Unit>? = null
  private var watched: FragmentActivity? = null
  private var last: AppStateStatus? = null
  private val observer = LifecycleEventObserver { _, event ->
    when (event) {
      Lifecycle.Event.ON_RESUME -> changed(AppStateStatus.ACTIVE)
      Lifecycle.Event.ON_STOP -> changed(AppStateStatus.BACKGROUND)
      else -> Unit
    }
  }

  init {
    // The newest one made is the only one that calls JavaScript: a reloaded bundle makes
    // a new one, and the last bundle's stops here.
    current?.get()?.stop()
    current = WeakReference(this)
  }

  override val currentState: AppStateStatus
    get() = read(attached())

  override fun setOnChange(onChange: Callback<(state: AppStateStatus) -> Unit>?) {
    stop()
    if (onChange == null || current?.get() !== this) return
    this.onChange = onChange
    // Closed by the runtime as it goes (a reload, the app's end), which stops this.
    RuntimeResources.register(this)
    // JavaScript can start before the Activity is attached (a debug build loading its
    // bundle does), so this waits to be told of one.
    AndroidHost.register(this)
    val activity = attached()
    last = read(activity)
    if (activity != null) watch(activity)
  }

  override fun onActivityAttached(activity: FragmentActivity) {
    if (onChange == null) return
    watch(activity)
    changed(read(activity))
  }

  override fun onActivityDetached() {
    unwatch()
  }

  override fun close() = dispose()

  override fun dispose() {
    stop()
    super.dispose()
  }

  private fun stop() {
    RuntimeResources.unregister(this)
    unwatch()
    onChange = null
  }

  private fun watch(activity: FragmentActivity) {
    if (watched === activity) return
    unwatch()
    watched = activity
    activity.lifecycle.addObserver(observer)
  }

  private fun unwatch() {
    watched?.lifecycle?.removeObserver(observer)
    watched = null
  }

  private fun changed(state: AppStateStatus) {
    val callback = onChange ?: return
    if (state == last) return
    last = state
    // The Activity can resume before the runtime does: this waits for it.
    RuntimeResources.whenActive {
      try {
        callback.callSync(state)
      } catch (error: Throwable) {
        android.util.Log.w("AppState", "onChange failed", error)
      }
    }
  }

  private fun attached(): FragmentActivity? =
    try {
      AndroidHost.activity
    } catch (_: IllegalStateException) {
      null
    }

  private fun read(activity: FragmentActivity?): AppStateStatus =
    if (activity != null && activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) AppStateStatus.ACTIVE
    else AppStateStatus.BACKGROUND

  companion object : HybridAppStateSpec.Companion {
    private var current: WeakReference<HybridAppState>? = null

    override fun constructor() = HybridAppState()
  }
}
