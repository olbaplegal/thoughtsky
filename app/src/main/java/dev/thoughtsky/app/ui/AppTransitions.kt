package dev.thoughtsky.app.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry

/** Duration of every screen transition. */
const val TRANSITION_MILLIS = 300

/**
 * Screen transitions of the [androidx.navigation.compose.NavHost]: slides only, never a fade.
 * Opening a screen slides it in from the right while the one below moves a third to the left;
 * going back does the opposite.
 */
object AppTransitions {
    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        slideInHorizontally(tween(TRANSITION_MILLIS)) { it }
    }
    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        slideOutHorizontally(tween(TRANSITION_MILLIS)) { -it / 3 }
    }
    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        slideInHorizontally(tween(TRANSITION_MILLIS)) { -it / 3 }
    }
    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        slideOutHorizontally(tween(TRANSITION_MILLIS)) { it }
    }
}
