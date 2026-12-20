package fixture.framework

import fixture.base.Greeting

public class Entry {
    public fun hello(): String = Greeting().hello()
}
