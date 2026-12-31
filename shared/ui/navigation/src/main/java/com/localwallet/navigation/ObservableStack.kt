package com.localwallet.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf

/** A stack Compose can watch, so Android can be told in time whether "back" stays in the app. */
@Stable
class ObservableStack<T> {
  private val items = mutableStateListOf<T>()

  fun push(item: T) {
    items.add(item)
  }

  fun pop(): T = items.removeAt(items.lastIndex)

  /** Takes out this very item, wherever it is. Nothing happens if it is already gone. */
  fun remove(item: T) {
    items.removeAll { it === item }
  }

  fun peek(): T = items.last()

  fun isEmpty(): Boolean = items.isEmpty()

  fun isNotEmpty(): Boolean = items.isNotEmpty()
}
