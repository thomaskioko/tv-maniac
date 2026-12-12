package fixture.app

import fixture.base.Greeting
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public class Greetings {
    public fun all(): ImmutableList<String> = persistentListOf(Greeting().hello(), platformName())
}
