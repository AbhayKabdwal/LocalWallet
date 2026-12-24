package com.localwallet.data.model.sync

interface Identifiable<ID : UniqueId> {
    val id: ID
}
