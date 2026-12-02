import java.nio.file.Files

tasks
    .matching { it.name.matches(Regex("symbolicLinkToAssemble.+AppleFrameworkForXcode.*Simulator.*")) }
    .configureEach {
        dependsOn(name.removePrefix("symbolicLinkTo").replaceFirstChar { it.lowercase() })
        outputs.upToDateWhen { false }
        val (configuration, target) =
            checkNotNull(
                Regex("symbolicLinkToAssemble(.+)AppleFrameworkForXcode(.+)").matchEntire(name),
            ) { "Preview link: unexpected task name $name" }.destructured
        val linkedFrameworkDir =
            layout.buildDirectory
                .dir("bin/${target.replaceFirstChar { it.lowercase() }}/${configuration.lowercase()}Framework")
                .get()
                .asFile
        doLast {
            val source = javaClass.getMethod("getFrameworkSymbolicLinkPath").invoke(this) as File
            check(Files.isSymbolicLink(source.toPath())) { "Preview link: expected a link at $source" }
            val builtProductsDir = checkNotNull(source.parentFile) { "Preview link: no products folder for $source" }
            val productsFolder = checkNotNull(builtProductsDir.parentFile) { "Preview link: no folder above $builtProductsDir" }
            val buildFolder = checkNotNull(productsFolder.parentFile) { "Preview link: no folder above $productsFolder" }
            val derivedDataRoot = checkNotNull(buildFolder.parentFile) { "Preview link: no folder above $buildFolder" }
            val configurationPlatform = builtProductsDir.name
            check(productsFolder.name == "Products") { "Preview link: expected a Products folder, got $productsFolder" }
            check(buildFolder.name == "Build") { "Preview link: expected a Build folder, got $buildFolder" }
            check('-' in configurationPlatform) { "Preview link: expected {Configuration}-{platform}, got $configurationPlatform" }
            val schemeName =
                if ('-' in derivedDataRoot.name) {
                    derivedDataRoot.name.substringBeforeLast('-')
                } else {
                    checkNotNull(System.getenv("SCHEME_NAME")) { "Preview link: no scheme name for ${derivedDataRoot.name}" }
                }
            val previewLink =
                buildFolder
                    .resolve("Intermediates.noindex")
                    .resolve("Previews")
                    .resolve(configurationPlatform.substringAfterLast('-'))
                    .resolve(schemeName)
                    .resolve("Products")
                    .resolve(configurationPlatform)
                    .resolve(source.name)
            previewLink.parentFile.mkdirs()
            Files.deleteIfExists(previewLink.toPath())
            Files.createSymbolicLink(previewLink.toPath(), source.toPath())
            val resourceBundles =
                checkNotNull(linkedFrameworkDir.listFiles { file -> file.extension == "bundle" }) {
                    "Preview link: no folder at $linkedFrameworkDir"
                }
            resourceBundles.forEach {
                val previewBundle = previewLink.parentFile.resolve(it.name)
                previewBundle.deleteRecursively()
                it.copyRecursively(previewBundle)
            }
            logger.lifecycle("Preview link: $previewLink -> $source")
        }
    }
