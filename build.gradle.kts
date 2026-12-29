plugins {
    kotlin("jvm") version "2.4.20"
}

group = "io.github.m4d1re"
version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.purpurmc.org/snapshots")
}

dependencies {
    compileOnly("org.purpurmc.purpur:purpur-api:26.3.build.2662-stable")
    compileOnly("net.luckperms:api:5.5")
    testImplementation(kotlin("test"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin { jvmToolchain(25) }

tasks.test { useJUnitPlatform() }

tasks.jar {
    from(configurations.runtimeClasspath.get().map { zipTree(it) })
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    exclude("**/module-info.class")
}

val resourcePack by tasks.registering(Zip::class) {
    from("resource-pack")
    archiveClassifier.set("pack")
}

tasks.assemble { dependsOn(resourcePack) }
