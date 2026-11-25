package app.vibeyfin.app.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.settings.HomeRowEntry

/** Home's rows for the Home rows page, with what changing them does. */
class HomeRowsEditing(
    val rows: List<HomeRowEntry>,
    val onMove: (String, Boolean) -> Unit,
    val onShow: (String, Boolean) -> Unit,
    val onRename: (String, String) -> Unit,
)

/** Every row of Home with a switch to show it and a menu to move or rename it; renaming asks for the name in a dialog. */
@Composable
internal fun HomeRowsEditor(editing: HomeRowsEditing) {
    var renaming by remember { mutableStateOf<HomeRowEntry?>(null) }

    Column {
        editing.rows.forEach { row -> HomeRowLine(row, editing) { renaming = row } }
    }

    renaming?.let { row -> RenameDialog(row, onSave = { editing.onRename(row.id, it) }, onDismiss = { renaming = null }) }
}

@Composable
private fun HomeRowLine(row: HomeRowEntry, editing: HomeRowsEditing, onRename: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }

    RowFrame(Modifier.toggleable(value = row.shown, role = Role.Switch) { editing.onShow(row.id, it) }) {
        RowText(row.title, help = null, Modifier.weight(1f))
        Switch(
            checked = row.shown,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VibeyFinTokens.Colors.onSpark,
                checkedTrackColor = VibeyFinTokens.Colors.spark,
                uncheckedThumbColor = VibeyFinTokens.Colors.inkMuted,
                uncheckedTrackColor = VibeyFinTokens.Colors.surface3,
            ),
        )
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
