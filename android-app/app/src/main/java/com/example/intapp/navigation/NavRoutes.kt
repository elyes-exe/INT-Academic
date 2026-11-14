package com.example.intapp.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface NavKey {
    @Serializable
    data object Login : NavKey

    @Serializable
    data object Signup : NavKey

    @Serializable
    data object Welcome : NavKey

    @Serializable
    data object Dashboard : NavKey

    @Serializable
    data object Timetable : NavKey

    @Serializable
    data object Announcements : NavKey

    @Serializable
    data object Management : NavKey

    @Serializable
    data object Exams : NavKey

    @Serializable
    data object Materials : NavKey

    @Serializable
    data object Students : NavKey

    @Serializable
    data object GroupChat : NavKey

    @Serializable
    data object Internships : NavKey

    @Serializable
    data object Academics : NavKey

    @Serializable
    data object Profile : NavKey

    @Serializable
    data object Settings : NavKey
}
