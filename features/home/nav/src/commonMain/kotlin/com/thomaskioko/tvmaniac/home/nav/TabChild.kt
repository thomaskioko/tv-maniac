package com.thomaskioko.tvmaniac.home.nav

import com.thomaskioko.tvmaniac.navigation.RootChild

/**
 * Wraps a tab presenter as a [RootChild], in the home screen's stack or in a parent screen that
 * draws its pages from the screen contents, such as My Shows and Progress.
 *
 * The screen content of each tab matches [presenter] by its concrete type, so [T] can be the
 * concrete presenter or a contract that it implements. Implements [RootChild] so each tab's back
 * stack can mix [TabChild] (tab roots) with other [RootChild] subtypes (pushed screens) inside
 * one [com.arkivanov.decompose.router.stack.ChildStack].
 *
 * @param T presenter type, or contract type, held by this tab child.
 * @property presenter tab presenter rendered by the screen content that matches it.
 */
public class TabChild<out T : Any>(public val presenter: T) : RootChild
