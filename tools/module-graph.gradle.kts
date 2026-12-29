import org.gradle.api.artifacts.FileCollectionDependency
import org.gradle.api.artifacts.result.UnresolvedDependencyResult

tasks.register("moduleGraph") {
    doLast {
        val output = file("build/reports/modules.tsv")
        output.parentFile.mkdirs()
        output.printWriter().use { writer ->
            subprojects.forEach { module ->
                module.configurations.filter { it.isCanBeResolved &&
                    it.name.matches(Regex("(debug|release|test)?(compile|runtime)Classpath", RegexOption.IGNORE_CASE))
                }.forEach { config ->
                    val graph = config.incoming.resolutionResult
                    graph.allDependencies.filterIsInstance<UnresolvedDependencyResult>().forEach {
                        error("Unresolved dependency in ${module.name}:${config.name}: ${it.requested}")
                    }
                    check(config.allDependencies.none { it is FileCollectionDependency }) {
                        "File dependency in ${module.name}:${config.name}"
                    }
                    // Component coordinates omit packaging, including explicit @aar requests.
                    if (module.name != "app") {
                        config.incoming.artifacts.artifacts.forEach { artifact ->
                            val type = artifact.variant.attributes.getAttribute(
                                org.gradle.api.artifacts.type.ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE
                            ).orEmpty()
                            val identity = "artifact:$type:${artifact.file.name}"
                            writer.println(listOf(module.name, config.name, identity).joinToString("\t"))
                        }
                    }
                    graph.allComponents.forEach { component ->
                        writer.println(listOf(module.name, config.name, component.id.displayName).joinToString("\t"))
                    }
                }
            }
        }
    }
}
