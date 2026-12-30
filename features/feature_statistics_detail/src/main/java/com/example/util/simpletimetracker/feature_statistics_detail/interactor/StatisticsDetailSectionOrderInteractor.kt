package com.example.util.simpletimetracker.feature_statistics_detail.interactor

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StatisticsDetailSectionOrderInteractor @Inject constructor() {

    val updates: SharedFlow<Unit> get() = _updates.asSharedFlow()

    private val _updates = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    suspend fun sendUpdate() {
        _updates.emit(Unit)
    }
}
