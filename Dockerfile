# -------------------------
# Stage 1 = build
# -------------------------
FROM eclipse-temurin:21-jdk AS build

# Use non-root uid during build is optional; build runs as root here
WORKDIR /app

# Copy Gradle wrapper and configuration first to leverage Docker layer cache
COPY gradlew .
COPY gradle/ gradle/
# copy gradle build files (adjust names if your project uses different filenames)
COPY build.gradle.kts settings.gradle.kts ./

# Make wrapper executable
RUN chmod +x ./gradlew

# Copy source
COPY src/ src/

# Build the bootJar (skip tests for faster image builds; remove -x test if you want tests)
# --no-daemon avoids daemon-related issues in containers
RUN ./gradlew bootJar --no-daemon -x test

# -------------------------
# Stage 2 = runtime
# -------------------------
FROM eclipse-temurin:21-jre-jammy

# Create non-root user
RUN useradd --create-home --shell /bin/bash appuser

WORKDIR /app

# Copy the Spring Boot jar from build stage.
# Adjust the source path if gradle output differs.
COPY --from=build /app/build/libs/zet-flow-spring-0.0.1-SNAPSHOT.jar ./app.jar

# Expose the port the app listens on
EXPOSE 8080

# Install curl for healthcheck (kept minimal)
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/*

# Switch to non-root
USER appuser

# Useful defaults for JVM container:
ENV JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseContainerSupport -Djava.security.egd=file:/dev/./urandom"

# Healthcheck uses actuator (if available at /actuator/health), otherwise it checks port.
HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || curl -f http://localhost:8080 || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
