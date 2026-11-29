package com.example.util.simpletimetracker.navigation.params.screen

import android.os.Parcelable
import com.example.util.simpletimetracker.domain.daysOfWeek.model.DayOfWeek
import kotlinx.parcelize.Parcelize

@Parcelize
data class RecordTypeGoalParams(
    val range: Range = Range.Daily,
    val type: Type = Type.Duration(0L),
    val subtype: Subtype = Subtype.Goal,
    val daysOfWeek: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
) : Parcelable {

    sealed interface Range : Parcelable {
        @Parcelize
        data object Session : Range

        @Parcelize
        data object Daily : Range

        @Parcelize
        data object Weekly : Range

        @Parcelize
        data object Monthly : Range

        @Parcelize
        data object Yearly : Range

        @Parcelize
        data object Overall : Range
    }

    sealed interface Type : Parcelable {
        val value: Long

        @Parcelize
        data class Duration(override val value: Long) : Type

        @Parcelize
        data class Count(override val value: Long) : Type
    }

    sealed interface Subtype : Parcelable {
        @Parcelize
        data object Goal : Subtype

        @Parcelize
        data object Limit : Subtype
    }
}
