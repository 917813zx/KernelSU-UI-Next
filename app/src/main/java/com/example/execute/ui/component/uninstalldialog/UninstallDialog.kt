package com.example.execute.ui.component.uninstalldialog

import androidx.compose.runtime.Composable
import com.example.execute.ui.LocalUiMode
import com.example.execute.ui.UiMode

@Composable
fun UninstallDialog(
    show: Boolean,
    onDismissRequest: () -> Unit
) {
    when (LocalUiMode.current) {
        UiMode.Miuix -> UninstallDialogMiuix(show, onDismissRequest)
        UiMode.Material -> UninstallDialogMaterial(show, onDismissRequest)
    }
}
