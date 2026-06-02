package com.ruizurraca.healthmanager.presentation.navigation

sealed class Screen(val route: String) {
    object Permissions : Screen("permissions")
    object Dashboard : Screen("dashboard")
    
    object Detail {
        const val route = "detail/{category}"
        fun createRoute(category: String) = "detail/$category"
    }

    object StepDay {
        const val route = "step_day/{epochDay}"
        fun createRoute(epochDay: Long) = "step_day/$epochDay"
    }

    object SleepDay {
        const val route = "sleep_day/{sessionId}"
        fun createRoute(sessionId: String) = "sleep_day/$sessionId"
    }

    object HeartRateDay {
        const val route = "heart_rate_day/{epochDay}"
        fun createRoute(epochDay: Long) = "heart_rate_day/$epochDay"
    }

    object Analysis {
        const val route = "analysis?category={category}"
        fun createRoute(category: String? = null) = if (category != null) "analysis?category=$category" else "analysis"
    }
}
