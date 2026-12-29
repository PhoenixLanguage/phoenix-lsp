plugins {
    id("java")
    kotlin("jvm")
}

dependencies {
    implementation(project(":phoenix-core"))
    implementation("org.eclipse.lsp4j:org.eclipse.lsp4j:1.0.0")
}

tasks.register<Jar>("fatJar") {
    archiveClassifier.set("all")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    manifest {
        attributes["Main-Class"] = "me.felek.phoenix.lsp.MainKt"
    }
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({ configurations.runtimeClasspath.get().filter { it.name.endsWith("jar") }.map { zipTree(it) } })
}

kotlin {
    jvmToolchain(25)
}
