# ---------- Stage 1: build the fat jar ----------
FROM eclipse-temurin:17-jdk AS build
WORKDIR /workspace

COPY gradlew .
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --version --no-daemon

COPY settings.gradle.kts build.gradle.kts gradle.properties ./
RUN ./gradlew dependencies --no-daemon

COPY src src
RUN ./gradlew shadowJar --no-daemon

# ---------- Stage 2: the image that actually runs ----------
FROM eclipse-temurin:17-jre

LABEL org.opencontainers.image.source="https://github.com/adamsulewski1/cicd-workshop"

RUN useradd --system --uid 10001 app
WORKDIR /app
COPY --from=build /workspace/build/libs/*-all.jar app.jar

ARG APP_VERSION=dev
ENV APP_VERSION=${APP_VERSION}

USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]