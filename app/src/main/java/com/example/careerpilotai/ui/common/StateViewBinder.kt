package com.example.careerpilotai.ui.common

import android.view.View
import androidx.core.view.isVisible
import com.example.careerpilotai.R
import com.example.careerpilotai.databinding.ViewOfflineBannerBinding
import com.example.careerpilotai.databinding.ViewStateEmptyBinding
import com.example.careerpilotai.databinding.ViewStateErrorBinding
import com.example.careerpilotai.databinding.ViewStateLoadingBinding

/**
 * Coordinates visibility across loading, content, empty, error, and offline views
 * so Fragments avoid duplicating state-switching boilerplate.
 */
class StateViewBinder(
    private val contentView: View,
    private val loadingBinding: ViewStateLoadingBinding,
    private val emptyBinding: ViewStateEmptyBinding,
    private val errorBinding: ViewStateErrorBinding,
    private val offlineBinding: ViewOfflineBannerBinding? = null,
    onRetry: (() -> Unit)? = null,
    onEmptyAction: (() -> Unit)? = null
) {
    init {
        errorBinding.btnRetry.setOnClickListener { onRetry?.invoke() }
        emptyBinding.btnEmptyAction.setOnClickListener { onEmptyAction?.invoke() }
        emptyBinding.btnEmptyAction.isVisible = onEmptyAction != null
    }

    fun <T> render(state: UiState<T>, onContent: (T) -> Unit) {
        loadingBinding.stateLoadingRoot.isVisible = state is UiState.Loading
        emptyBinding.stateEmptyRoot.isVisible = state is UiState.Empty
        errorBinding.stateErrorRoot.isVisible = state is UiState.Error
        contentView.isVisible = state is UiState.Content

        when (state) {
            is UiState.Loading -> {
                offlineBinding?.offlineBannerRoot?.isVisible = false
            }

            is UiState.Content -> {
                offlineBinding?.offlineBannerRoot?.isVisible = state.isOffline
                onContent(state.data)
            }

            is UiState.Empty -> {
                offlineBinding?.offlineBannerRoot?.isVisible = false
                val ctx = emptyBinding.root.context
                emptyBinding.txtEmptyTitle.text =
                    state.title ?: ctx.getString(R.string.state_empty_title_default)
                emptyBinding.txtEmptyBody.text =
                    state.message ?: ctx.getString(R.string.state_empty_body_default)
            }

            is UiState.Error -> {
                offlineBinding?.offlineBannerRoot?.isVisible = false
                val ctx = errorBinding.root.context
                errorBinding.txtErrorBody.text =
                    state.message ?: ctx.getString(R.string.state_error_body_default)
            }
        }
    }
}

