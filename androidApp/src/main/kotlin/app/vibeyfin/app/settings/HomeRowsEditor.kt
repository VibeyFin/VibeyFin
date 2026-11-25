package app.vibeyfin.app.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.zIndex
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.settings.HomeRowEntry
import app.vibeyfin.ui.settings.HomeRowLookEntry
import kotlin.math.abs

/** Home's rows for the Home rows page, with what changing them does. */
class HomeRowsEditing(
    val rows: List<HomeRowEntry>,
    val onMove: (String, Boolean) -> Unit,
    val onShow: (String, Boolean) -> Unit,
    val onRename: (String, String) -> Unit,
    /** The rows were dragged into this order, every row's id. */
    val onReorder: (List<String>) -> Unit,
    /** A row was tapped: its own page is about it now. */
    val onOpenRow: (String) -> Unit,
    /** The row whose own page is open, for its preview. */
    val look: HomeRowLookEntry?,
)

/**
 * Every row of Home with a handle to drag it, a switch to show it and a menu to move or rename it; renaming asks for the name in a
 * dialog. The handle drags the row at once; it swaps with a neighbour once it passes that row's middle, and the order is saved when it
 * is let go. The menu's Move up and Move down do the same for TalkBack, which can't drag.
 */
@Composable
internal fun HomeRowsEditor(editing: HomeRowsEditing, onOpenRow: (String) -> Unit) {
    val order: SnapshotStateList<HomeRowEntry> = remember { mutableStateListOf() }
    val heights: MutableMap<String, Int> = remember { mutableMapOf() }
    var renaming by remember { mutableStateOf<HomeRowEntry?>(null) }
    var dragging by remember { mutableStateOf<String?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    // The order just dropped, kept on screen until the saved rows come back in it, so the list never jumps back for a moment
    var dropped by remember { mutableStateOf<List<String>?>(null) }
    val haptics: HapticFeedback = LocalHapticFeedback.current

    LaunchedEffect(editing.rows, dragging) {
        val saved: List<String> = editing.rows.map { it.id }

        if (dragging == null && (dropped == null || dropped == saved)) {
            dropped = null
            order.clear()
            order.addAll(editing.rows)
        } else if (dragging == null) {
            // A switch or a rename while the drop is being saved: keep the dropped order, with the rows' new values
            val byId: Map<String, HomeRowEntry> = editing.rows.associateBy { it.id }
            order.indices.forEach { index -> byId[order[index].id]?.let { order[index] = it } }
        }
    }

    fun drag(amount: Float) {
        offset += amount
        val index: Int = order.indexOfFirst { it.id == dragging }
        val neighbour: Int = if (offset > 0) index + 1 else index - 1
        val height: Int = order.getOrNull(neighbour)?.let { heights[it.id] } ?: return

        if (abs(offset) > height / 2f) {
            order.add(neighbour, order.removeAt(index))
            offset -= if (neighbour > index) height else -height
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun drop() {
        val ids: List<String> = order.map { it.id }

        if (ids != editing.rows.map { it.id }) {
            dropped = ids
            editing.onReorder(ids)
        }
        dragging = null
        offset = 0f
    }

    Column {
        order.forEach { row ->
            key(row.id) {
                val lifted: Boolean = dragging == row.id

                HomeRowLine(
                    row,
                    editing,
                    onRename = { renaming = row },
                    onOpen = { onOpenRow(row.id) },
                    handle = Modifier.pointerInput(row.id) {
                        detectDragGestures(
                            onDragStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                dragging = row.id
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                drag(amount.y)
                            },
                            onDragEnd = { drop() },
                            onDragCancel = { drop() },
                        )
                    },
                    modifier = Modifier
                        .onSizeChanged { heights[row.id] = it.height }
                        .zIndex(if (lifted) 1f else 0f)
                        .graphicsLayer { translationY = if (lifted) offset else 0f }
                        .background(if (lifted) VibeyFinTokens.Colors.surface3 else Color.Transparent),
                )
            }
        }
    }

    renaming?.let { row -> RenameDialog(row, onSave = { editing.onRename(row.id, it) }, onDismiss = { renaming = null }) }
}

@Composable
private fun HomeRowLine(row: HomeRowEntry, editing: HomeRowsEditing, onRename: () -> Unit, onOpen: () -> Unit, handle: Modifier, modifier: Modifier) {
    var menuOpen by remember { mutableStateOf(false) }

    RowFrame(modifier) {
        Icon(Icons.Filled.Menu, contentDescription = null, tint = VibeyFinTokens.Colors.inkMuted, modifier = handle.size(VibeyFinTokens.Space.s5))
        // The title opens the row's own page; the switch shows or hides it
        Row(
            if (row.opensPage) Modifier.weight(1f).clickable(role = Role.Button, onClick = onOpen) else Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4),
        ) {
            RowText(row.title, help = null, Modifier.weight(1f))
            Switch(
                checked = row.shown,
                onCheckedChange = { editing.onShow(row.id, it) },
                enabled = row.canHide,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = VibeyFinTokens.Colors.onSpark,
                    checkedTrackColor = VibeyFinTokens.Colors.spark,
                    uncheckedThumbColor = VibeyFinTokens.Colors.inkMuted,
                    uncheckedTrackColor = VibeyFinTokens.Colors.surface3,
                ),
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = Strings.homeRowsActions(row.title), tint = VibeyFinTokens.Colors.inkMuted)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                val close: (() -> Unit) -> () -> Unit = { action ->
                    {
                        menuOpen = false
                        action()
                    }
                }

                MenuEntry(Strings.homeRowsMoveUp, row.canMoveUp, close { editing.onMove(row.id, true) })
                MenuEntry(Strings.homeRowsMoveDown, row.canMoveDown, close { editing.onMove(row.id, false) })
                if (row.canRename) MenuEntry(Strings.homeRowsRename, enabled = true, close(onRename))
                if (row.name != null) MenuEntry(Strings.homeRowsResetName, enabled = true, close { editing.onRename(row.id, "") })
            }
        }
    }
}

@Composable
private fun MenuEntry(label: String, enabled: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(label) }, enabled = enabled, onClick = onClick)
}

@Composable
private fun RenameDialog(row: HomeRowEntry, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember(row.id) { mutableStateOf(row.title) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.homeRowsRenameTitle) },
        text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = {
            TextButton({
                onSave(name)
                onDismiss()
            }) { Text(Strings.homeRowsRenameSave) }
        },
        dismissButton = { TextButton(onDismiss) { Text(Strings.cancel) } },
    )
}
