plugins {
    java
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "gilek"
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        val localIdePath = providers.gradleProperty("localIdePath")
        if (localIdePath.isPresent) {
            local(localIdePath.get())
        } else {
            phpstorm(providers.gradleProperty("platformVersion"))
        }
        bundledPlugin("com.jetbrains.php")
    }
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

intellijPlatform {
    pluginConfiguration {
        version = providers.gradleProperty("pluginVersion")
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            untilBuild = providers.gradleProperty("pluginUntilBuild")
        }
    }
    signing {
        certificateChain = providers.environmentVariable("INTELLIJ_CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("INTELLIJ_PRIVATE_KEY")
        password = providers.environmentVariable("INTELLIJ_PRIVATE_KEY_PASSWORD")
    }
    publishing {
        token = providers.environmentVariable("INTELLIJ_PUBLISH_TOKEN")
        channels = providers.gradleProperty("pluginChannel").map { listOf(it) }.orElse(
            providers.gradleProperty("pluginVersion").map {
                listOf(if ('-' in it) "beta" else "default")
            }
        )
    }
    pluginVerification {
        ides {
            val verificationIdePath = providers.gradleProperty("verificationIdePath")
            if (verificationIdePath.isPresent) {
                local(verificationIdePath.get())
            } else {
                recommended()
            }
        }
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

tasks.test {
    useJUnitPlatform()
    maxHeapSize = "1g"
}

tasks.verifyPluginSignature {
    inputArchiveFile.set(tasks.signPlugin.flatMap { it.signedArchiveFile })
}
