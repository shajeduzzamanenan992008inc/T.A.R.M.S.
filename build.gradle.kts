buildscript {
    // Dependabot reports vulnerable transitive Maven artifacts that the Android and
    // Kotlin Gradle plugins pull onto their own classpath (apksig, UTP, builder, Kotlin).
    // Those plugins pin the transitives to old releases, so the build classpath is forced
    // onto patched versions here. None of these libraries are shipped inside the app.
    configurations.classpath {
        resolutionStrategy {
            force(
                "org.bouncycastle:bcprov-jdk18on:1.87",
                "org.bouncycastle:bcpkix-jdk18on:1.87",
                "org.bouncycastle:bcutil-jdk18on:1.87",
                "com.google.guava:guava:33.8.0-jre",
                "com.google.protobuf:protobuf-java:3.25.5",
                "com.google.protobuf:protobuf-java-util:4.37.0",
                "com.google.protobuf:protobuf-kotlin:3.25.5",
                "org.jdom:jdom2:2.0.6.1",
                "org.bitbucket.b_c:jose4j:0.9.7",
                "org.apache.httpcomponents:httpclient:4.5.14",
                "org.apache.commons:commons-lang3:3.22.0"
            )
            eachDependency {
                if (requested.group == "io.netty") {
                    useVersion("4.1.139.Final")
                }
            }
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.secrets) apply false
}

allprojects {
    configurations.configureEach {
        resolutionStrategy {
            force(
                "org.bouncycastle:bcprov-jdk18on:1.87",
                "org.bouncycastle:bcpkix-jdk18on:1.87",
                "org.bouncycastle:bcutil-jdk18on:1.87",
                "com.google.guava:guava:33.8.0-jre",
                "com.google.protobuf:protobuf-java:3.25.5",
                "com.google.protobuf:protobuf-java-util:4.37.0",
                "com.google.protobuf:protobuf-kotlin:3.25.5",
                "org.jdom:jdom2:2.0.6.1",
                "org.bitbucket.b_c:jose4j:0.9.7",
                "org.apache.httpcomponents:httpclient:4.5.14",
                "org.apache.commons:commons-lang3:3.22.0"
            )
            eachDependency {
                if (requested.group == "io.netty") {
                    useVersion("4.1.139.Final")
                }
            }
        }
    }
}
