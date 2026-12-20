package com.example.execute.ui.component.markdown

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * UI-only markdown placeholder.
 *
 * The original KernelSU implementation renders HTML through WebView and bundled
 * HTML/CSS/JavaScript assets. Those frontend files are intentionally removed in
 * this UI-only project, so content is rendered as selectable Compose text.
 */
@Composable
fun GithubMarkdown(
    content: String,
    isMarkdown: Boolean = false,
    onLoadingChange: (Boolean) -> Unit = {},
    containerColor: Color? = null,
) {
    LaunchedEffect(content, isMarkdown) {
        onLoadingChange(false)
    }

    SelectionContainer {
        Text(
            text = content,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
