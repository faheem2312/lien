FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace

COPY pom.xml ./pom.xml
COPY location/pom.xml ./location/pom.xml
COPY location/src ./location/src

RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    mvn -B -N install && mvn -B -f location/pom.xml package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S lien && adduser -S lien -G lien
COPY --from=build /workspace/location/target/location-service-*.jar /app/app.jar
RUN chown lien:lien /app/app.jar

USER lien
EXPOSE 8085

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]