# ---------- Stage 1: build the JAR with Maven ----------
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline || true
COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---------- Stage 2: small runtime image ----------
FROM eclipse-temurin:17-jre-jammy
RUN addgroup --system app && adduser --system --ingroup app app
WORKDIR /app
COPY --from=build /app/target/attendance-system.jar app.jar
USER app
EXPOSE 8080
# Memory-friendly defaults for small free-tier hosts
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k"
# Render injects PORT; the app reads it (see server.port in application.properties)
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
