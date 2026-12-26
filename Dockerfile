# Build the jar with the full JDK. Tests run in CI, not here.
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN ./mvnw -B -ntp -q package -Dmaven.test.skip=true

# A Java runtime with only the modules that the service uses. A new library may need another module.
FROM eclipse-temurin:25-jdk-alpine AS runtime
RUN jlink --add-modules java.base,java.management,java.naming,java.net.http,java.security.jgss,java.sql,jdk.httpserver \
      --strip-java-debug-attributes --no-man-pages --no-header-files --compress=zip-6 --output /java \
 # The class data archive makes startup faster and saves memory. It must match the object headers.
 && /java/bin/java -XX:+UseCompactObjectHeaders -Xshare:dump > /dev/null

# The final image has only that runtime and the application.
FROM alpine:3.24
COPY --from=runtime /java /java
ENV PATH="/java/bin:${PATH}"
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /app/target/lib lib
COPY --from=build /app/target/uptime-monitor.jar .
USER app
# Settings for a small server: a simple garbage collector, a small heap, and smaller object headers.
# The service exits if the heap is full, so Docker can restart it. Override the variable to change them.
ENV JDK_JAVA_OPTIONS="-XX:+UseSerialGC -XX:+UseCompactObjectHeaders -Xms16m -Xmx96m -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=15s --start-period=30s \
    CMD wget -q -O /dev/null "http://127.0.0.1:${PORT:-8080}/healthz" || exit 1
ENTRYPOINT ["java", "-jar", "uptime-monitor.jar"]
