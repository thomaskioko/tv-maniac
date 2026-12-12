package fixture.ksp.processor

import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration

private const val ANNOTATION = "fixture.ksp.Generate"

class GenerateProcessor(private val environment: SymbolProcessorEnvironment) : SymbolProcessor {
  override fun process(resolver: Resolver): List<KSAnnotated> {
    resolver.getSymbolsWithAnnotation(ANNOTATION)
      .filterIsInstance<KSClassDeclaration>()
      .forEach { declaration ->
        val name = declaration.simpleName.asString()
        val packageName = declaration.packageName.asString()
        environment.codeGenerator.createNewFile(Dependencies(false), packageName, name + "Generated").bufferedWriter().use { writer ->
          writer.write("package $packageName\n\npublic object ${name}Generated {\n  public const val SOURCE: String = \"$name\"\n}\n")
        }
      }
    return emptyList()
  }
}

class GenerateProcessorProvider : SymbolProcessorProvider {
  override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor = GenerateProcessor(environment)
}
