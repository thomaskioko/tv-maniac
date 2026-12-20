package fixture.serialization

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable

@Serializable
public data class Greeting(val text: String)

public fun greetingSerializer(): KSerializer<Greeting> = Greeting.serializer()
