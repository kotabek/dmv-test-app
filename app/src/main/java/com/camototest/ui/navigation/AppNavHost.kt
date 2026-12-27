package com.camototest.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.camototest.R
import com.camototest.domain.model.StyleFilter
import com.camototest.ui.common.PlaceholderScreen
import com.camototest.ui.home.HomeScreen
import com.camototest.ui.practice.PracticeScreen
import com.camototest.ui.practice.SessionScreen
import com.camototest.ui.settings.AboutScreen
import com.camototest.ui.settings.SettingsScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val back: () -> Unit = { navController.popBackStack() }

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onStartExam = { navController.navigate(Routes.EXAM) },
                onPractice = { navController.navigate(Routes.PRACTICE) },
                onReview = {
                    navController.navigate(Routes.reviewSession(size = REVIEW_BATCH))
                },
                onBrowse = { navController.navigate(Routes.BROWSE) },
                onStats = { navController.navigate(Routes.STATS) },
                onSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(Routes.PRACTICE) {
            PracticeScreen(
                onBack = back,
                onStart = { categoryId, style, size ->
                    navController.navigate(Routes.practiceSession(categoryId, style, size))
                },
            )
        }

        composable(
            route = Routes.SESSION,
            arguments = listOf(
                navArgument(Routes.ARG_MODE) { type = NavType.StringType },
                navArgument(Routes.ARG_CATEGORY) {
                    type = NavType.StringType
                    defaultValue = Routes.ALL_TOPICS
                },
                navArgument(Routes.ARG_STYLE) {
                    type = NavType.StringType
                    defaultValue = StyleFilter.ALL.name
                },
                navArgument(Routes.ARG_SIZE) {
                    type = NavType.IntType
                    defaultValue = 10
                },
            ),
        ) { entry ->
            SessionScreen(
                onDone = back,
                onRestart = {
                    // Pop and re-push so the ViewModel (and therefore the seed) is rebuilt.
                    val route = entry.destination.route
                    navController.popBackStack()
                    if (route != null) {
                        navController.navigate(
                            entry.arguments.let { args ->
                                val mode = args?.getString(Routes.ARG_MODE) ?: Routes.MODE_PRACTICE
                                val category = args?.getString(Routes.ARG_CATEGORY)
                                    ?: Routes.ALL_TOPICS
                                val style = args?.getString(Routes.ARG_STYLE)
                                    ?: StyleFilter.ALL.name
                                val size = args?.getInt(Routes.ARG_SIZE) ?: 10
                                "session/$mode?${Routes.ARG_CATEGORY}=$category" +
                                    "&${Routes.ARG_STYLE}=$style&${Routes.ARG_SIZE}=$size"
                            },
                        )
                    }
                },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = back,
                onAbout = { navController.navigate(Routes.ABOUT) },
            )
        }

        composable(Routes.ABOUT) { AboutScreen(onBack = back) }

        composable(Routes.EXAM) {
            PlaceholderScreen(
                title = stringResource(R.string.action_start_exam),
                body = stringResource(R.string.soon_exam),
                onBack = back,
            )
        }
        composable(Routes.BROWSE) {
            PlaceholderScreen(
                title = stringResource(R.string.action_browse),
                body = stringResource(R.string.soon_browse),
                onBack = back,
            )
        }
        composable(Routes.STATS) {
            PlaceholderScreen(
                title = stringResource(R.string.action_stats),
                body = stringResource(R.string.soon_stats),
                onBack = back,
            )
        }
    }
}

private const val REVIEW_BATCH = 20
