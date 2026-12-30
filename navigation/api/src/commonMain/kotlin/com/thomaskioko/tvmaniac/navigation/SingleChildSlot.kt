package com.thomaskioko.tvmaniac.navigation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.slot.SlotNavigation
import com.arkivanov.decompose.router.slot.activate
import com.arkivanov.decompose.router.slot.childSlot
import com.arkivanov.decompose.router.slot.dismiss
import com.arkivanov.decompose.value.Value
import kotlinx.serialization.builtins.serializer

/**
 * Slot for one kind of child that needs no route, such as onboarding. An open slot is saved, so the
 * child comes back with its own saved state when Android recreates the activity.
 *
 * @param componentContext context of the component that owns the slot.
 * @param key key of the slot, unique in its owner.
 * @param childFactory creates the child each time the slot opens.
 */
public class SingleChildSlot<T : Any>(
    componentContext: ComponentContext,
    key: String,
    childFactory: (ComponentContext) -> T,
) {
    private val navigation = SlotNavigation<Unit>()

    public val value: Value<ChildSlot<*, T>> = componentContext.childSlot(
        source = navigation,
        serializer = Unit.serializer(),
        key = key,
        childFactory = { _, childContext -> childFactory(childContext) },
    )

    public fun show() {
        navigation.activate(Unit)
    }

    public fun dismiss() {
        navigation.dismiss()
    }
}
