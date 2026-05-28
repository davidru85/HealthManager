package com.ruizurraca.healthmanager.presentation.navigation

sealed class Screen(val route: String) {
    object Permissions : Screen("permissions")
    object Dashboard : Screen("dashboard")
    
    object Detail {
        const val route = "detail/{category}"
        fun createRoute(category: String) = "detail/$category"
    }

    object Analysis {
        const val route = "analysis?category={category}"
        fun createRoute(category: String? = null) = if (category != null) "analysis?category=$category" else "analysis"
    }
}
