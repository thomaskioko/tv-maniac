package fixture.metro

import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.createGraph
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable

@Inject
public class Greeter {
  public fun hello(): String = "hello"
}

@DependencyGraph
public interface FixtureGraph {
  public val greeter: Greeter
}

public fun fixtureGraph(): FixtureGraph = createGraph()

@Serializable
public data class Greeting(val text: String)

public fun greetingSerializer(): KSerializer<Greeting> = Greeting.serializer()
