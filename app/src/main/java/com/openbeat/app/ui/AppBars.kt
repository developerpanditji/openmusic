package com.openbeat.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.openbeat.app.R
import com.openbeat.app.ui.theme.LocalPalette

enum class Tab(val label: String, @DrawableRes val icon: Int) {
    HOME("Home", R.drawable.ic_home),
    SEARCH("Search", R.drawable.ic_search),
    LIBRARY("Library", R.drawable.ic_library),
}

/** The rounded Home / Search / Library bar that floats over the screen. */
@Composable
fun FloatingNavBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val palette = LocalPalette.current
    Surface(
        modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
        shape = CircleShape,
        color = palette.surface,
        shadowElevation = 8.dp,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(8.dp).selectableGroup(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            Tab.entries.forEach { tab ->
                val isSelected = tab == selected
                val color: Color = if (isSelected) palette.background else palette.muted
                Column(
                    Modifier
                        .clip(CircleShape)
                        .background(if (isSelected) palette.text else Color.Transparent)
                        .selectable(isSelected, role = Role.Tab) { onSelect(tab) }
                        .widthIn(min = 86.dp)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(painterResource(tab.icon), null, Modifier.size(20.dp), tint = color)
                    Text(tab.label, color = color, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
