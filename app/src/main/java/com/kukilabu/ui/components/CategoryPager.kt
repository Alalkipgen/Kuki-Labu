package com.kukilabu.ui.components

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * One page per category — a book, a search filter, a Saved tab — that
 * follows a sideways swipe, kept in step with the chips or tabs above it
 * (see docs/DECISIONS.md). A tap on a chip changes [selected] and the
 * pager slides there (jumps, with Remove animations on); a swipe that
 * settles on another page reports it through [onSelect], so the chips
 * and the page always agree. Each page scrolls vertically on its own:
 * the pager only takes a mostly-sideways drag. Only the page on screen
 * is composed, and its neighbour while a swipe is under way.
 */
@Composable
fun <T> CategoryPager(
    categories: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    key: (T) -> Any = { it ?: "all" },
    content: @Composable (T) -> Unit,
) {
    val selectedIndex = categories.indexOf(selected)
    val pagerState = rememberPagerState(initialPage = selectedIndex.coerceAtLeast(0)) { categories.size }
    val reduceMotion = rememberReduceMotion()
    val currentCategories by rememberUpdatedState(categories)
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    // A tap (or a request from elsewhere) moved the selection: follow it.
    LaunchedEffect(selectedIndex, categories.size) {
        if (selectedIndex < 0 || selectedIndex == pagerState.targetPage) return@LaunchedEffect
        if (reduceMotion) pagerState.scrollToPage(selectedIndex) else pagerState.animateScrollToPage(selectedIndex)
    }
    // A swipe settled on a page: select it. The settled page changes only
    // once the pager rests, so a tap's slide past a middle page never
    // selects that page on the way.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { index ->
            // Until the selection is among the pages (a saved book while the
            // books still load), the pager has nothing to report.
            if (currentSelected !in currentCategories || index !in currentCategories.indices) return@collect
            val category = currentCategories[index]
            if (category != currentSelected) currentOnSelect(category)
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = modifier,
        key = { index -> key(categories[index]) },
        verticalAlignment = Alignment.Top,
    ) { index ->
        content(categories[index])
    }
}
