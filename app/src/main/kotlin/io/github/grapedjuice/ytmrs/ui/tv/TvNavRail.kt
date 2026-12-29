package io.github.grapedjuice.ytmrs.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.Tab
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.tight

/**
 * Left-side navigation rail for Android TV.
 * Replaces the phone's floating bottom pill so the 16:9 screen stays spacious and D-pad Left
 * reliably reaches navigation from any page.
 */
@Composable
internal fun TvNavRail(
    selected: Tab,
    hasPlaying: Boolean,
    onSelect: (Tab) -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(TV_RAIL_WIDTH)
            .fillMaxHeight()
            .background(Ytm.bg.copy(alpha = 0.96f))
            .padding(vertical = 24.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Aeri",
            color = Ytm.accentText,
            style = tight(18.sp, FontWeight.ExtraBold),
            maxLines = 1,
        )
        Text(
            text = "TV",
            color = Ytm.dim,
            style = tight(10.sp, FontWeight.Bold),
            maxLines = 1,
        )
        Spacer(Modifier.height(12.dp))
        TvRailItem(
            icon = Icons.Home,
            label = stringResource(R.string.nav_home),
            selected = selected == Tab.Home,
            onClick = { onSelect(Tab.Home) },
        )
        TvRailItem(
            icon = Icons.Search,
            label = stringResource(R.string.nav_search),
            selected = selected == Tab.Search,
            onClick = { onSelect(Tab.Search) },
        )
        TvRailItem(
            icon = Icons.Library,
            label = stringResource(R.string.nav_library),
            selected = selected == Tab.Library,
            onClick = { onSelect(Tab.Library) },
        )
        Spacer(Modifier.weight(1f))
        if (hasPlaying) {
            TvRailItem(
                icon = Icons.PlaySolid,
                label = stringResource(R.string.now_playing),
                selected = false,
                tint = Ytm.accentText,
                onClick = onOpenNowPlaying,
            )
        }
    }
}

@Composable
private fun TvRailItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val source = remember { MutableInteractionSource() }
    val fg = tint ?: if (selected) Ytm.navSelFg else Ytm.navFgDim
    val bg = if (selected) Ytm.navSel else Color.Transparent
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusRing(shape = shape, color = Ytm.accentText.copy(alpha = 0.95f), scaleOnFocus = 1.06f)
            .clip(shape)
            .background(bg)
            .clickable(interactionSource = source, indication = null, role = Role.Tab, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = label,
                color = fg,
                style = tight(11.sp, if (selected) FontWeight.Bold else FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
