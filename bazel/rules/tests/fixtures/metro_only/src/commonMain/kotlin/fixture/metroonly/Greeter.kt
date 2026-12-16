package fixture.metroonly

import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.createGraph

@Inject
public class Greeter {
  public fun hello(): String = "hello"
}

@DependencyGraph
public interface FixtureGraph {
  public val greeter: Greeter
}

public fun fixtureGraph(): FixtureGraph = createGraph()
