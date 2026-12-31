import xyz.jpenilla.runpaper.task.RunServer

plugins {
    java
    `maven-publish`
    id("xyz.jpenilla.run-paper") version "3.2.0"
}

group = providers.gradleProperty("project_group").get()
version = providers.gradleProperty("project_version").get()
description = "Boss bars and action bars for Paper servers."

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:${property("paper_version")}")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

tasks.processResources {
    filteringCharset = "UTF-8"
    val properties = mapOf(
        "version" to project.version.toString(),
        "description" to project.description.toString()
    )
    inputs.properties(properties)
    filesMatching("paper-plugin.yml") {
        expand(properties)
    }
}

// Other plugins compile against this jar. It holds only the public API package.
val apiJar = tasks.register<Jar>("apiJar") {
    group = "build"
    description = "Builds the API jar for other plugins."
    archiveBaseName.set("brylnd-notify-api")
    from(sourceSets.main.get().output) {
        include("dev/sono/brylndnotify/api/**")
    }
}

tasks.named("build") {
    dependsOn(apiJar)
}

// Publishes the plugin and API jars to GitHub Packages. The release workflow runs this with GITHUB_TOKEN.
publishing {
    publications {
        create<MavenPublication>("plugin") {
            groupId = project.group.toString()
            artifactId = "brylnd-notify"
            version = project.version.toString()
            artifact(tasks.jar)
            pom {
                name.set("brylnd-notify")
                description.set(project.description.toString())
            }
        }
        create<MavenPublication>("api") {
            groupId = project.group.toString()
            artifactId = "brylnd-notify-api"
            version = project.version.toString()
            artifact(apiJar)
            pom {
                name.set("brylnd-notify-api")
                description.set("Public API for the brylnd-notify Paper plugin.")
            }
        }
    }
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/berrylandmc/brylnd-notify")
            credentials {
                username = System.getenv("GITHUB_ACTOR")
                password = System.getenv("GITHUB_TOKEN")
            }
        }
    }
}

tasks.register<RunServer>("run-paper") {
    group = "run paper"
    description = "Runs a Paper server with the plugin installed."
    workingDir("run")
    minecraftVersion("26.4.1")
    pluginJars.from(tasks.jar.flatMap { it.archiveFile })
    jvmArgs("-Ddisable.watchdog=true")
}
