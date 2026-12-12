FROM eclipse-temurin:21-jdk AS build

RUN apt-get update \
    && apt-get install -y --no-install-recommends postgresql \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY gradlew ./
RUN chmod +x gradlew
COPY gradle/ gradle/
COPY build.gradle.kts settings.gradle.kts ./

RUN --mount=type=cache,target=/root/.gradle ./gradlew help --no-daemon

COPY . .

RUN --mount=type=cache,target=/root/.gradle \
    service postgresql start \
    && su postgres -s /bin/bash -c "psql -c \"ALTER USER postgres WITH PASSWORD 'postgres'\" -c 'CREATE DATABASE tlearn'" \
    && ./gradlew bootJar --no-daemon \
    && cp "$(ls build/libs/*.jar | grep -v plain)" app.jar

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=build /app/app.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
