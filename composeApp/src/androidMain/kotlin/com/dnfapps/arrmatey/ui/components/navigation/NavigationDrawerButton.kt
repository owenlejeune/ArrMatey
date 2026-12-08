package com.dnfapps.arrmatey.ui.components.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import com.dnfapps.arrmatey.navigation.navigationManager
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.open_navigation_drawer
import com.dnfapps.arrmatey.utils.mokoString

@Composable
fun NavigationDrawerButton() {
    val navManager = navigationManager
    IconButton(onClick = {
        navManager.openDrawer()
    }) {
        Icon(Icons.Default.Menu, contentDescription = mokoString(MR.strings.open_navigation_drawer))
    }
}
