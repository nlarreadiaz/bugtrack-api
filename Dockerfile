# 1. Build the application with the full JDK
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Dependencies change less often than the code, so Docker can reuse this layer
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B dependency:go-offline

COPY src/main src/main
RUN ./mvnw -B package -Dmaven.test.skip=true && mv target/bugtrack-api-*.jar app.jar

# 2. Run it with a smaller image that only has Java, and without administrator rights
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system bugtrack
USER bugtrack
COPY --from=build /app/app.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
