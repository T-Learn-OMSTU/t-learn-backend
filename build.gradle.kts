plugins {
    kotlin("jvm") version "2.3.21"
    kotlin("plugin.spring") version "2.3.21"
    id("org.springframework.boot") version "4.1.2"
    id("io.spring.dependency-management") version "1.1.7"
    id("org.jlleitschuh.gradle.ktlint") version "13.1.0"
    id("org.jooq.jooq-codegen-gradle") version "3.21.10"
    id("org.flywaydb.flyway") version "12.4.0"
    id("org.openapi.generator") version "7.14.0"
}

buildscript {
    repositories {
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
    dependencies {
        classpath("org.flywaydb:flyway-database-postgresql:12.4.0")
        classpath("org.postgresql:postgresql:42.7.14")
    }
}

group = "ru.tlearn"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-data-redis")
    implementation("org.springframework.boot:spring-boot-starter-thymeleaf")
    implementation("org.springframework.boot:spring-boot-starter-mail")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-jooq")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("tools.jackson.module:jackson-module-kotlin")
    runtimeOnly("org.postgresql:postgresql")
    testImplementation("org.springframework.security:spring-security-test")
    testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
    testImplementation("org.springframework.boot:spring-boot-starter-jooq-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.mockito.kotlin:mockito-kotlin:6.4.0")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    jooqCodegen("org.jooq:jooq-meta-extensions:3.21.10")
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict", "-Xannotation-default-target=param-property")
    }
    sourceSets {
        main {
            kotlin.srcDir("build/generated-src/jooq/main")
            kotlin.srcDir("build/generated-src/openapi/src/main/kotlin")
        }
    }
}

ktlint {
    filter {
        exclude { element ->
            element.file.path
                .replace('\\', '/')
                .contains("/generated-src/")
        }
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
}

jooq {
    configuration {

        generator {
            name = "org.jooq.codegen.KotlinGenerator"

            database {
                name = "org.jooq.meta.extensions.ddl.DDLDatabase"
                inputSchema = "PUBLIC"
                includes = ".*"

                properties {
                    property {
                        key = "scripts"
                        value = "src/main/resources/db/migration/*.sql"
                    }
                    property {
                        key = "sort"
                        value = "flyway"
                    }
                    property {
                        key = "defaultNameCase"
                        value = "lower"
                    }
                }
            }

            generate {
                isPojos = true
                isDaos = false
            }

            target {
                packageName = "ru.tlearn.jooq"
                directory = "build/generated-src/jooq/main"
            }
        }
    }
}

flyway {
    locations = arrayOf("filesystem:src/main/resources/db/migration")
}

openApiGenerate {
    generatorName.set("kotlin-spring")
    inputSpec.set("$rootDir/api/openapi.yaml")
    outputDir.set(layout.buildDirectory.dir("generated-src/openapi").map { it.asFile.path })
    typeMappings.put("DateTime", "Instant")
    importMappings.put("Instant", "java.time.Instant")
    schemaMappings.put("Card", "ru.tlearn.api.model.Card")
    schemaMappings.put("NewCard", "ru.tlearn.api.model.NewCard")
    schemaMappings.put("RotationCard", "ru.tlearn.api.model.RotationCard")
    apiPackage.set("ru.tlearn.api")
    modelPackage.set("ru.tlearn.api.model")
    invokerPackage.set("ru.tlearn.api.invoker")

    configOptions.set(
        mapOf(
            "interfaceOnly" to "true",
            "useTags" to "true",
            "useSpringBoot3" to "true",
            "documentationProvider" to "none",
            "useBeanValidation" to "true",
            "skipOperationExample" to "true",
        ),
    )

    globalProperties.set(
        mapOf(
            "apis" to "",
            "models" to "",
            "modelDocs" to "false",
            "apiDocs" to "false",
            "apiTests" to "false",
            "modelTests" to "false",
            "supportingFiles" to "false",
        ),
    )
}

tasks.named("jooqCodegen") {
    inputs.files(
        fileTree("src/main/resources/db/migration"),
    )
}

tasks.register("generateDatabase") {
    group = "database"
    description = "Applies Flyway migrations and generates jOOQ classes"

    dependsOn("jooqCodegen")
}

tasks.named("openApiGenerate") {
    inputs.files(fileTree("$rootDir/api"))
}

tasks.named("compileKotlin") {
    dependsOn("generateDatabase")
    dependsOn("openApiGenerate")
}

tasks.named("runKtlintCheckOverMainSourceSet") {
    dependsOn("jooqCodegen")
    dependsOn("openApiGenerate")
}
