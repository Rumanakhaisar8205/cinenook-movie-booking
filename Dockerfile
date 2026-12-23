FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src src
RUN mvn -B -ntp package -DskipTests
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 app && mkdir -p /app/data && chown -R app /app
WORKDIR /app
COPY --from=build --chown=app /build/target/cinenook-1.0.0.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java","-XX:TieredStopAtLevel=1","-jar","app.jar"]
