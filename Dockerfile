# Build the Spring Boot application with Java 21 and Maven.
FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn -B clean package -DskipTests

# Run the packaged application on a lightweight Java 21 runtime.
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/target/the-game-online-1.0.0.jar app.jar

EXPOSE 8080

# Render provides PORT at runtime; use 8080 for local Docker runs.
ENTRYPOINT ["sh", "-c", "exec java -jar app.jar --server.port=${PORT:-8080}"]
