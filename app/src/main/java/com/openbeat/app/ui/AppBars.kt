package com.openbeat.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openbeat.app.R
import com.openbeat.app.ui.theme.LocalPalette

enum class Tab(val label: String, @DrawableRes val icon: Int) {
    HOME("Home", R.drawable.ic_home),
    SEARCH("Search", R.drawable.ic_search),
    LIBRARY("Library", R.drawable.ic_library),
}

/**
 * The rounded bar that floats over the screen: Home, Search, Library, and Settings.
 * Settings is not a tab; it opens a dialog.
 */
@Composable
fun FloatingNavBar(selected: Tab, onSelect: (Tab) -> Unit, onSettings: () -> Unit) {
    val palette = LocalPalette.current
    Surface(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        shape = CircleShape,
        color = palette.surface,
        shadowElevation = 8.dp,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(8.dp).selectableGroup(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            Tab.entries.forEach { tab ->
                NavItem(tab.icon, tab.label, tab == selected, Role.Tab) { onSelect(tab) }
            }
            NavItem(R.drawable.ic_settings, "Settings", false, Role.Button, onSettings)
        }
    }
}

@Composable
private fun RowScope.NavItem(
    @DrawableRes icon: Int,
    label: String,
    selected: Boolean,
    role: Role,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    val color: Color = if (selected) palette.background else palette.muted
    Column(
        Modifier
            .weight(1f)
            .clip(CircleShape)
            .background(if (selected) palette.text else Color.Transparent)
            .selectable(selected, role = role, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(icon), null, Modifier.size(20.dp), tint = color)
        // Four labels have to fit side by side, so they grow only a little with large text.
        val style = MaterialTheme.typography.labelSmall
        val shrink = (LocalDensity.current.fontScale / 1.1f).coerceAtLeast(1f)
        Text(
            label,
            color = color,
            style = style.copy(fontSize = style.fontSize / shrink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
