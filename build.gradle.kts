plugins {
    java
    id("org.springframework.boot") version "3.4.2"
    id("io.spring.dependency-management") version "1.1.7"
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter")

    // 终端 I/O（TUI 框架的底层驱动）
    implementation("org.jline:jline:3.28.0")

    // Markdown terminal rendering
    implementation("com.github.ajalt.mordant:mordant:3.0.2")
    implementation("com.github.ajalt.mordant:mordant-markdown:3.0.2")

    // MCP SDK
    implementation("io.modelcontextprotocol.sdk:mcp:1.1.3")

    // LLM SDKs
    implementation("com.anthropic:anthropic-java:2.34.0")
    implementation("com.openai:openai-java:4.37.0")

    // Web server (Remote mode)
    implementation("io.javalin:javalin:6.6.0")

    // Config & JSON
    implementation("org.yaml:snakeyaml:2.2")
    implementation("com.fasterxml.jackson.core:jackson-databind")

    // Test
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.junit.jupiter:junit-jupiter")
}

// Javalin 6 需要 Jetty 11；Spring Boot BOM 会把 Jetty 升到 12，导致 NoSuchMethodError
configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.eclipse.jetty" || requested.group == "org.eclipse.jetty.websocket") {
            useVersion("11.0.25")
            because("Javalin 6 requires Jetty 11")
        }
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.test {
    useJUnitPlatform()
}

tasks.bootJar {
    archiveBaseName.set("mewcode")
    archiveClassifier.set("")
    archiveVersion.set("")
}

// 兼容旧命令：原先 shadow 插件已换成 Spring Boot，shadowJar 等价于 bootJar
tasks.register("shadowJar") {
    dependsOn(tasks.bootJar)
    group = "build"
    description = "Alias for bootJar (Spring Boot fat jar)"
}
