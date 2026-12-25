package com.hanhanawa.walnxdo.ui.screen.main

import com.hanhanawa.walnxdo.model.homeTopics
import androidx.annotation.StringRes
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.TopicSummary

internal data class HomePage(
    val key: String,
    @StringRes val headerTitleRes: Int,
    val topics: List<TopicSummary>,
)

internal fun homeFeedPages(): List<HomePage> = listOf(
    HomePage(key = "home", headerTitleRes = R.string.tab_home, topics = homeTopics()),
    HomePage(key = "profile", headerTitleRes = R.string.tab_profile, topics = emptyList()),
)
