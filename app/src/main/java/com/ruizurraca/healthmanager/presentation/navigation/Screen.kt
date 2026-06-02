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

    object ActivityDetail {
        const val route = "activity_detail/{activityId}"
        fun createRoute(activityId: String) = "activity_detail/$activityId"
    }

    object Analysis {
        const val route = "analysis?category={category}&activityId={activityId}"
        fun createRoute(category: String? = null, activityId: String? = null): String {
            val params = buildList {
                if (category != null) add("category=$category")
                if (activityId != null) add("activityId=$activityId")
            }
            return if (params.isEmpty()) "analysis" else "analysis?${params.joinToString("&")}"
        }
    }
}
