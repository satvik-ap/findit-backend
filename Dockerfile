# Stage 1: Build the Spring Boot application with Java 17
FROM eclipse-temurin:17-jdk AS builder

WORKDIR /app

# Copy only Gradle wrapper, build configuration, and source code (excludes .env, secrets, and local DB files)
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
COPY src ./src

# Make gradlew executable and build the executable Spring Boot JAR
RUN chmod +x ./gradlew && ./gradlew bootJar --no-daemon

# Stage 2: Run the application with a lightweight Java 17 JRE
FROM eclipse-temurin:17-jre

WORKDIR /app

# Copy the generated Spring Boot JAR from the builder stage
COPY --from=builder /app/build/libs/*.jar app.jar

EXPOSE 8080

# Use Render's PORT environment variable, defaulting to 8080
ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar app.jar"]
