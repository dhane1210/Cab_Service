# syntax=docker/dockerfile:1
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /build

COPY --chmod=0755 mvnw ./
COPY .mvn/ .mvn/
COPY pom.xml ./
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S cab && adduser -S -G cab cab
COPY --from=build /build/target/CabService-*.jar /app/cab-service.jar
USER cab

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/cab-service.jar"]
