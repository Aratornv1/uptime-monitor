# Build the jar with the full JDK. Tests run in CI, not here.
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN ./mvnw -B -ntp -q package -Dmaven.test.skip=true

# The final image has only the Java runtime and the application.
FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /app/target/lib lib
COPY --from=build /app/target/uptime-monitor.jar .
USER app
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=15s --start-period=30s \
    CMD wget -q -O /dev/null "http://127.0.0.1:${PORT:-8080}/healthz" || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "uptime-monitor.jar"]
