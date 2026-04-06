FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
# Override java.version for Docker (JDK 21 available in image)
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn package -DskipTests -Djava.version=21 -q

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
