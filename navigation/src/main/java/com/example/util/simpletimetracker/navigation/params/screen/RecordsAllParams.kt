package com.example.util.simpletimetracker.navigation.params.screen

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class RecordsAllParams(
    val filter: List<RecordsFilterParam> = emptyList(),
    // When set, replaces the date filter and includes records that overlap this range.
    val overlapRange: RangeParams? = null,
) : Parcelable, ScreenParams