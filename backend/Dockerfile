FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

COPY gradlew build.gradle.kts settings.gradle.kts /app/
COPY gradle /app/gradle

# Cache Gradle deps first
RUN ./gradlew --no-daemon dependencies

COPY src /app/src
RUN ./gradlew --no-daemon bootJar

FROM eclipse-temurin:21-jre

WORKDIR /app
COPY --from=build /app/build/libs/*.jar /app/app.jar

EXPOSE 8080

ENV PORT=8080
CMD ["java", "-jar", "/app/app.jar"]
