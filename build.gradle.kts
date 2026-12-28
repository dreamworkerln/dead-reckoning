plugins {
    base
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.android) apply false
    // Keep AGP and KGP in the same parent plugin classloader.
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.kover) apply false
}
val detektCli by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}
dependencies {
    detektCli(libs.detekt.cli)
}
tasks.register<JavaExec>("detektSources") {
    group = "verification"
    classpath = detektCli
    mainClass.set("io.gitlab.arturbosch.detekt.cli.Main")
    val inputs = listOf("navigation-core", "host-tools", "app")
        .map { file("$it/src/main/kotlin") }.filter { it.isDirectory }
    val report = layout.buildDirectory.file("reports/detekt/detekt.xml")
    args("--input", inputs.joinToString(","), "--config", file("config/detekt.yml").path,
        "--build-upon-default-config", "--report", "checkstyle:${report.get().asFile.path}")
    doFirst { report.get().asFile.parentFile.mkdirs() }
}

val kotlinParser by configurations.creating
dependencies {
    kotlinParser("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.3.21")
}
tasks.register<JavaExec>("sourceMetrics") {
    classpath = kotlinParser
    mainClass.set(file("tools/SourceMetrics.java").absolutePath)
    args("navigation-core", "host-tools", "app")
}

allprojects {
    configurations.configureEach {
        if (name in setOf("compileClasspath", "runtimeClasspath", "testCompileClasspath",
                "testRuntimeClasspath", "debugCompileClasspath", "debugRuntimeClasspath",
                "releaseCompileClasspath", "releaseRuntimeClasspath", "detektCli", "kotlinParser")) {
            resolutionStrategy.activateDependencyLocking()
        }
    }
}

tasks.register("moduleGraph") {
    doLast {
        val output = file("build/reports/modules.tsv")
        output.parentFile.mkdirs()
        output.printWriter().use { writer ->
            subprojects.forEach { module ->
                module.configurations.filter { it.isCanBeResolved && it.name.endsWith("Classpath", true) }
                    .filter { it.name.matches(Regex("(debug|release|test)?(compile|runtime)Classpath", RegexOption.IGNORE_CASE)) }
                    .forEach { config ->
                        config.incoming.resolutionResult.allComponents.forEach { component ->
                            writer.println(listOf(module.name, config.name, component.id.displayName).joinToString("\t"))
                        }
                    }
            }
        }
    }
}
