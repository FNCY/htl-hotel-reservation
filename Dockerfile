# Etap 1: budowanie aplikacji
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY config config
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q -DskipTests package

# Etap 2: obraz uruchomieniowy bez narzędzi budowania, proces bez uprawnień root
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 htl
WORKDIR /app
COPY --from=build /app/target/htl-hotel-reservation-*.jar app.jar
USER htl
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
