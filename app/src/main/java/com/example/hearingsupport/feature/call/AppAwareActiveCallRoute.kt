package com.example.hearingsupport.feature.call

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun AppAwareActiveCallRoute(
    viewModel: ActiveCallViewModel = hiltViewModel(),
    onBackAfterEnd: () -> Unit
) {
    LocalizedActiveCallRoute(
        viewModel = viewModel,
        onBackAfterEnd = onBackAfterEnd
    )
}
