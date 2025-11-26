# Dockerfile
# --- Build stage (Maven) ---
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /workspace

# cache deps
COPY pom.xml .
RUN mvn -B -q -DskipTests dependency:go-offline

# build
COPY src ./src
RUN mvn -B -DskipTests clean package && \
    JAR="$(ls target/*.jar | grep -v 'original' | head -n 1)" && \
    cp "$JAR" /workspace/app.jar

# --- Run stage (distroless JRE 21) ---
FROM gcr.io/distroless/java21-debian12
ENV JAVA_TOOL_OPTIONS="-Xms512m -Xmx512m -XX:+AlwaysPreTouch"
WORKDIR /app
COPY --from=builder /workspace/app.jar /app/app.jar
EXPOSE 8080
USER nonroot:nonroot
ENTRYPOINT ["java","-jar","/app/app.jar"]
