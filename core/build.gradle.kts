// Pure Kotlin domain module: no Android dependencies, so its tests,
// coverage and mutation testing run on any JVM.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.detekt)
    alias(libs.plugins.kover)
    alias(libs.plugins.pitest)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

kover {
    reports {
        verify {
            rule {
                minBound(90)
            }
        }
    }
}

pitest {
    junit5PluginVersion.set(null as String?)
    targetClasses.set(listOf("com.sidequests.core.*"))
    // Code the Kotlin compiler writes for us (serializers, data class members) is not ours to test.
    excludedClasses.set(listOf("*\$\$serializer", "*\$Companion\$serializer"))
    excludedMethods.set(listOf("component*", "copy", "copy\$default", "equals", "hashCode", "toString"))
    threads.set(4)
    outputFormats.set(listOf("HTML", "XML"))
    timestampedReports.set(false)
    mutationThreshold.set(90)
}
