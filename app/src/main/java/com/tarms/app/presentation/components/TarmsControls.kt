package com.tarms.app.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.tarms.app.presentation.animation.TarmsAnimatedEmblem
import com.tarms.app.presentation.animation.TarmsMotion
import com.tarms.app.presentation.animation.rememberReducedMotionEnabled
import com.tarms.app.presentation.animation.tarmsPressableScale

enum class TarmsButtonStyle {
    PRIMARY,
    SECONDARY,
    DANGER,
    DANGER_FILLED,
    SUBTLE,
}

@Composable
fun TARMSButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TarmsButtonStyle = TarmsButtonStyle.PRIMARY,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingTestTag: String? = null,
    icon: ImageVector? = null,
    testTag: String? = null,
) {
    val interactive = enabled && !isLoading
    val baseModifier = modifier
        .minimumInteractiveComponentSize()
        .tarmsPressableScale(enabled = interactive)
        .let { if (testTag != null) it.testTag(testTag) else it }

    @Composable
    fun RowScope.ButtonContent(spinnerColor: Color) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(16.dp)
                    .let { if (loadingTestTag != null) it.testTag(loadingTestTag) else it },
                strokeWidth = 2.dp,
                color = spinnerColor,
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }

    when (style) {
        TarmsButtonStyle.PRIMARY -> {
            Button(
                onClick = onClick,
                enabled = interactive,
                shape = MaterialTheme.shapes.small,
                modifier = baseModifier,
            ) {
                ButtonContent(MaterialTheme.colorScheme.onPrimary)
            }
        }

        TarmsButtonStyle.DANGER_FILLED -> {
            Button(
                onClick = onClick,
                enabled = interactive,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = baseModifier,
            ) {
                ButtonContent(MaterialTheme.colorScheme.onError)
            }
        }

        TarmsButtonStyle.SECONDARY -> {
            OutlinedButton(
                onClick = onClick,
                enabled = interactive,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = baseModifier,
            ) {
                ButtonContent(MaterialTheme.colorScheme.primary)
            }
        }

        TarmsButtonStyle.DANGER -> {
            OutlinedButton(
                onClick = onClick,
                enabled = interactive,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                modifier = baseModifier,
            ) {
                ButtonContent(MaterialTheme.colorScheme.error)
            }
        }

        TarmsButtonStyle.SUBTLE -> {
            TextButton(
                onClick = onClick,
                enabled = interactive,
                shape = MaterialTheme.shapes.small,
                modifier = baseModifier,
            ) {
                ButtonContent(MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/**
 * Adaptive dual-button layout that aligns side-by-side on standard/large screens
 * and automatically stacks vertically on ultra-compact widths (< 310dp) or large
 * accessibility font scales (>= 1.35f) to prevent wrapped/clipped button labels.
 */
@Composable
fun TARMSActionRow(
    modifier: Modifier = Modifier,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth >= 310.dp && fontScale < 1.35f) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                first(Modifier.weight(1f))
                second(Modifier.weight(1f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                first(Modifier.fillMaxWidth())
                second(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun TARMSIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .tarmsPressableScale(enabled = enabled),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
        )
    }
}

@Composable
fun TARMSInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    isError: Boolean = false,
    supportingText: (@Composable () -> Unit)? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    bringIntoViewOnFocus: Boolean = true,
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var isFocused by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)

    LaunchedEffect(isFocused, imeBottomPx, bringIntoViewOnFocus) {
        if (bringIntoViewOnFocus && isFocused) {
            bringIntoViewRequester.bringIntoView()
        }
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        enabled = enabled,
        singleLine = singleLine,
        isError = isError,
        supportingText = supportingText,
        leadingIcon = if (leadingIcon != null) {
            { Icon(imageVector = leadingIcon, contentDescription = null) }
        } else {
            null
        },
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.35f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusChanged { isFocused = it.isFocused },
    )
}

@Composable
fun TARMSLoadingIndicator(
    message: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TarmsAnimatedEmblem(size = 84.dp, animate = true)
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun LoadingStateView(
    message: String,
    modifier: Modifier = Modifier,
) = TARMSLoadingIndicator(message = message, modifier = modifier)

@Composable
fun TARMSEmptyState(
    title: String,
    description: String,
    icon: ImageVector = Icons.Outlined.Info,
    actionLabel: String? = null,
    actionTestTag: String = "state_action_button",
    modifier: Modifier = Modifier,
    onAction: (() -> Unit)? = null,
) {
    EmptyOrErrorStateCard(
        icon = icon,
        title = title,
        description = description,
        isError = false,
        actionLabel = actionLabel,
        actionTestTag = actionTestTag,
        modifier = modifier,
        onAction = onAction,
    )
}

@Composable
fun TARMSErrorState(
    title: String,
    description: String,
    actionLabel: String? = null,
    actionTestTag: String = "state_action_button",
    modifier: Modifier = Modifier,
    onAction: (() -> Unit)? = null,
) {
    EmptyOrErrorStateCard(
        icon = Icons.Outlined.ErrorOutline,
        title = title,
        description = description,
        isError = true,
        actionLabel = actionLabel,
        actionTestTag = actionTestTag,
        modifier = modifier,
        onAction = onAction,
    )
}

@Composable
fun EmptyOrErrorStateCard(
    icon: ImageVector = Icons.Outlined.Info,
    title: String,
    description: String,
    isError: Boolean = false,
    actionLabel: String? = null,
    actionTestTag: String = "state_action_button",
    modifier: Modifier = Modifier,
    onAction: (() -> Unit)? = null,
) {
    val accent = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    TARMSCard(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        highlighted = !isError,
        accentColor = accent,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = accent.copy(alpha = 0.14f),
            ) {
                Icon(
                    imageVector = if (isError) Icons.Outlined.ErrorOutline else icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(7.dp).size(18.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            TARMSButton(
                label = actionLabel,
                onClick = onAction,
                style = if (isError) TarmsButtonStyle.DANGER else TarmsButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth(),
                testTag = actionTestTag,
            )
        }
    }
}

@Composable
fun TARMSAnimatedDialog(
    onDismissRequest: () -> Unit,
    title: String,
    icon: ImageVector? = null,
    iconTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    body: @Composable ColumnScope.() -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            AnimatedVisibility(
                visible = true,
                enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(TarmsMotion.FAST_MS)) + scaleIn(tween(TarmsMotion.STATE_TRANSITION_MS), 0.96f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                        )
                    }
                    Text(title, style = MaterialTheme.typography.titleLarge)
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = body,
            )
        },
        confirmButton = confirmButton,
        dismissButton = dismissButton,
    )
}
