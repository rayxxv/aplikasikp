# Stage 1: Build the Ktor backend application
FROM gradle:8.5-jdk17 AS build
WORKDIR /app

# Copy gradle wrapper, properties and settings first to cache dependencies download
COPY gradle /app/gradle
COPY gradlew /app/gradlew
COPY settings.gradle.kts /app/settings.gradle.kts
COPY build.gradle.kts /app/build.gradle.kts
COPY gradle.properties /app/gradle.properties

# Copy project module definitions
COPY backend/build.gradle.kts /app/backend/build.gradle.kts
COPY app/build.gradle.kts /app/app/build.gradle.kts

# Resolve and cache all dependencies (takes time on first build, but will be cached afterwards)
RUN ./gradlew :backend:dependencies --no-daemon

# Copy the actual source code (which changes frequently)
COPY . /app

# Build and distribute
RUN ./gradlew :backend:installDist --no-daemon

# Stage 2: Run the Ktor backend application using Eclipse Temurin JRE 17
FROM eclipse-temurin:17-jre
EXPOSE 8082
WORKDIR /app

# Copy built application distribution from build stage
COPY --from=build /app/backend/build/install/backend /app

# Run the backend executable script
CMD ["./bin/backend"]
