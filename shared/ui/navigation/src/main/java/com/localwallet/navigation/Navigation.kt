package com.localwallet.navigation

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Stable
@Singleton
class Navigation @Inject constructor() {
  var currentScreen: Screen? by mutableStateOf(null)
    private set

  @Deprecated("Legacy code. Don't use it, please.")
  val modalBackHandling: ObservableStack<ModalBackHandler> = ObservableStack()

  @Deprecated("Legacy code. Use Compose `BackHandler {}` instead.")
  val onBackPressed: MutableMap<Screen, () -> Boolean> = mutableStateMapOf()

  /** Screens with a handler above that can still be the last one before leaving the app. */
  val leavesAppOnBack: MutableMap<Screen, () -> Boolean> = mutableStateMapOf()

  private val backStack = ObservableStack<Screen>()
  var lastScreen: Screen? = null
    private set

  /** Whether [currentScreen] was reached by going back, so it can come in from that side. */
  var wentBack: Boolean = false
    private set

  @Deprecated("Legacy code. Don't use it, please.")
  data class ModalBackHandler(
    val id: UUID,
    val onBackPressed: () -> Boolean
  )

  fun navigateTo(screen: Screen) {
    lastScreen?.let(backStack::push)
    wentBack = false
    switchScreen(screen)
  }

  fun backStackEmpty() = backStack.isEmpty()

  private fun popBackStack() {
    backStack.pop()
  }

  @Deprecated("Legacy code. Don't use it, please.")
  fun onBackPressed(): Boolean {
    if (modalBackHandling.isNotEmpty()) {
      return modalBackHandling.peek().onBackPressed()
    }
    val specialHandling = onBackPressed.getOrDefault(currentScreen) { false }.invoke()
    return specialHandling || back()
  }

  /** Whether "back" does something in the app. If not, Android can preview leaving it. */
  fun handlesBack(): Boolean {
    val screen = currentScreen
    return modalBackHandling.isNotEmpty() || backStack.isNotEmpty() ||
      (screen in onBackPressed && leavesAppOnBack[screen]?.invoke() != true)
  }

  fun back(): Boolean {
    if (backStack.isNotEmpty()) {
      wentBack = true
      switchScreen(backStack.pop())
      return true
    }
    return false
  }

  private fun switchScreen(screen: Screen) {
    this.currentScreen = screen
    lastScreen = screen
  }

  fun resetBackStack() {
    while (!backStackEmpty()) {
      popBackStack()
    }
    lastScreen = null
  }
}
