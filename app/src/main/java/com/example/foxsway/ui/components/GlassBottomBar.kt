package com.example.foxsway.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.example.foxsway.R
import com.example.foxsway.ui.theme.FoxOrange
import com.example.foxsway.ui.theme.TextSecondary

@Composable
fun FoxSwayBottomBar(
    librarySelected: Boolean,
    onHomeClick: () -> Unit,
    onLibraryClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = FoxOrange,
        selectedTextColor = FoxOrange,
        indicatorColor = FoxOrange.copy(alpha = 0.14f),
        unselectedIconColor = TextSecondary,
        unselectedTextColor = TextSecondary,
    )
    NavigationBar(
        containerColor = Color(0xFF141417),
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        NavigationBarItem(
            selected = !librarySelected, onClick = onHomeClick, colors = colors,
            icon = { Icon(Icons.Filled.Home, null) }, label = { Text("Home", color = LocalContentColor.current) },
        )
        NavigationBarItem(
            selected = librarySelected, onClick = onLibraryClick, colors = colors,
            icon = { Icon(painterResource(R.drawable.ic_library), null) }, label = { Text("Library", color = LocalContentColor.current) },
        )
        NavigationBarItem(
            selected = false, onClick = onSettingsClick, colors = colors,
            icon = { Icon(Icons.Filled.Settings, null) }, label = { Text("Settings", color = LocalContentColor.current) },
        )
    }
}
