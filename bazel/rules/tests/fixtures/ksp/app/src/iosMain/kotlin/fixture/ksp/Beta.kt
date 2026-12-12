package fixture.ksp

@Generate
public class Beta {
  public fun source(): String = BetaNativeGenerated.SOURCE + GammaNativeGenerated.SOURCE + DeltaNativeGenerated.SOURCE
}
