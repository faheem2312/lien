# Stage 1: Build & test using Maven + JDK 21
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace

COPY pom.xml ./pom.xml
COPY identity/pom.xml ./identity/pom.xml
COPY identity/src ./identity/src

# Cache ~/.m2 across builds and only download what identity actually uses
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -N install && mvn -B -f identity/pom.xml package

# Stage 2: Minimal non-root runtime image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S lien && adduser -S lien -G lien
COPY --from=build /workspace/identity/target/identity-service-*.jar /app/app.jar
RUN chown lien:lien /app/app.jar

USER lien
EXPOSE 8081

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]