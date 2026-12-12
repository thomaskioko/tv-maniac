package fixture

import dev.zacsweers.metro.Inject
import fixture.db.FixtureDatabase

@Inject
public class FixtureRepository(private val database: FixtureDatabase) {
    public fun count(): Long = database.fixtureQueries.count().executeAsOne()
}
