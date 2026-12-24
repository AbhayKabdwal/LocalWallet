package com.localwallet.data.repository.fake

import com.localwallet.base.TestDispatchersProvider
import com.localwallet.data.DataObserver
import com.localwallet.data.repository.RepositoryMemoFactory
import org.jetbrains.annotations.VisibleForTesting

@VisibleForTesting
fun fakeRepositoryMemoFactory(): RepositoryMemoFactory = RepositoryMemoFactory(
    dataObserver = DataObserver(),
    dispatchers = TestDispatchersProvider
)