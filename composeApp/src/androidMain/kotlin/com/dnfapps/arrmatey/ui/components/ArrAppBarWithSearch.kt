package com.dnfapps.arrmatey.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandIn
import androidx.compose.animation.shrinkOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AppBarWithSearch
import androidx.compose.material3.AppBarWithSearchColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarScrollBehavior
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dnfapps.arrmatey.entensions.isCollapsed
import com.dnfapps.arrmatey.entensions.isExpanded
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.utils.mokoString
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArrAppBarWithSearch(
    textFieldState: TextFieldState,
    modifier: Modifier = Modifier,
    inputFieldModifier: Modifier = Modifier,
    textFieldEnabled: Boolean = true,
    searchBarState: SearchBarState = rememberSearchBarState(),
    searchPlaceholder: String = mokoString(MR.strings.search),
    scrollBehavior: SearchBarScrollBehavior = SearchBarDefaults.enterAlwaysSearchBarScrollBehavior(),
    colors: AppBarWithSearchColors = SearchBarDefaults.appBarWithSearchColors(),
    onSearch: ((String) -> Unit)? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    leadingIcon: @Composable () -> Unit = { Icon(Icons.Default.Search, null) },
    trailingIcon: @Composable () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val softwareKeyboardController = LocalSoftwareKeyboardController.current

    BackHandler(enabled = searchBarState.isExpanded()) {
        scope.launch {
            searchBarState.animateToCollapsed()
        }
    }

    LaunchedEffect(textFieldEnabled) {
        if (!textFieldEnabled && searchBarState.isExpanded()) {
            searchBarState.animateToCollapsed()
        }
    }

    val inputField =
        @Composable {
            Box {
                SearchBarDefaults.InputField(
                    modifier = inputFieldModifier,
                    textFieldState = textFieldState,
                    searchBarState = searchBarState,
                    enabled = textFieldEnabled,
                    colors = SearchBarDefaults.inputFieldColors(),
                    onSearch = { query ->
                        softwareKeyboardController?.hide()
                        onSearch?.invoke(query)
                    },
                    placeholder = {
                        Text(
                            modifier = Modifier.clearAndSetSemantics {},
                            text = searchPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        if (searchBarState.isExpanded()) {
                            IconButton(onClick = { scope.launch { searchBarState.animateToCollapsed() } }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = mokoString(MR.strings.back))
                            }
                        } else {
                            leadingIcon()
                        }
                    },
                    trailingIcon = {
                        AnimatedContent(
                            targetState = textFieldState.text.isNotEmpty(),
                        ) { isNotEmpty ->
                            if (isNotEmpty) {
                                IconButton(onClick = { textFieldState.clearText() }) {
                                    Icon(Icons.Default.Close, contentDescription = mokoString(MR.strings.clear))
                                }
                            } else {
                                trailingIcon()
                            }
                        }
                    },
                )

                if (!textFieldEnabled) {
                    Box(
                        modifier =
                        Modifier
                            .matchParentSize()
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            },
                    )
                }
            }
        }

    AppBarWithSearch(
        state = searchBarState,
        scrollBehavior = scrollBehavior,
        colors = colors,
        inputField = inputField,
        modifier = modifier.fillMaxWidth(),
        contentPadding = WindowInsets.statusBars.asPaddingValues(),
        windowInsets = WindowInsets(0.dp),
        navigationIcon = {
            AnimatedVisibility(
                visible = searchBarState.isCollapsed(),
                enter = expandIn(),
                exit = shrinkOut(),
                content = { navigationIcon() },
            )
        },
        actions = {
            AnimatedVisibility(
                visible = searchBarState.isCollapsed(),
                enter = expandIn(),
                exit = shrinkOut(),
            ) {
                Row { actions() }
            }
        },
    )
}
