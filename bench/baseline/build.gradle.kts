import java.security.MessageDigest

plugins {
    kotlin("jvm") version "2.2.21"
    application
}
kotlin { jvmToolchain(17) }
dependencies { implementation(project(":core")) }
application { mainClass.set("br.com.pausa.bench.MainKt") }
tasks.named("installDist") {
    doLast {
        val sha = MessageDigest.getInstance("SHA-256")
        listOf(project(":core").file("src/main/kotlin/br/com/pausa/core/StudyRules.kt"),
            file("src/main/kotlin/br/com/pausa/bench/Main.kt")).forEach {
            sha.update(it.readBytes()); sha.update(byteArrayOf(0))
        }
        layout.buildDirectory.file("install/acclivitas-baseline/source.sha256").get().asFile
            .writeText(sha.digest().joinToString("") { "%02x".format(it) } + "\n")
    }
}
