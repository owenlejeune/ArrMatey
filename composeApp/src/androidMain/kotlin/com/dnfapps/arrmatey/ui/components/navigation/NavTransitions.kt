package com.dnfapps.arrmatey.ui.components.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme

private const val PEEK_FRACTION = 4 // incoming/outgoing peek offset = width / 4

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val navMotionScheme = MotionScheme.expressive()

// New content slides in from the right, old content slides partway left with a fade
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun forwardSlideTransform(): ContentTransform = slideInHorizontally(navMotionScheme.defaultSpatialSpec()) { it } +
    fadeIn(navMotionScheme.defaultEffectsSpec()) togetherWith
    slideOutHorizontally(navMotionScheme.defaultSpatialSpec()) { -it / PEEK_FRACTION } +
    fadeOut(navMotionScheme.defaultEffectsSpec())

// Non-predictive back (button / on-screen up): old content slides out to the right
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun popSlideTransform(): ContentTransform = slideInHorizontally(navMotionScheme.defaultSpatialSpec()) { -it / PEEK_FRACTION } +
    fadeIn(navMotionScheme.defaultEffectsSpec()) togetherWith
    slideOutHorizontally(navMotionScheme.defaultSpatialSpec()) { it } +
    fadeOut(navMotionScheme.defaultEffectsSpec())

// Predictive-back pop: same shape as popSlideTransform, driven by gesture progress
fun predictivePopSlideTransform(): ContentTransform = popSlideTransform()
