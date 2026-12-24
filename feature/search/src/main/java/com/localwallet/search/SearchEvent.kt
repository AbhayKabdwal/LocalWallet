package com.localwallet.search

sealed interface SearchEvent {
    data class Search(val query: String) : SearchEvent
}
