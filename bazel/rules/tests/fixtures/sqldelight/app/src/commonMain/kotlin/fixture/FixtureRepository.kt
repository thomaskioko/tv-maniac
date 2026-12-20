package fixture

import fixture.db.FixtureDatabase

public class FixtureRepository(private val database: FixtureDatabase) {
  public fun count(): Long = database.fixtureQueries.count().executeAsOne()
}
