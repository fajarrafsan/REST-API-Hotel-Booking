FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY pom.xml mvnw mvnw.cmd ./
COPY .mvn .mvn
COPY hotel-service/hotel-service hotel-service/hotel-service
COPY common common
RUN chmod +x mvnw && ./mvnw install -N -f pom.xml && ./mvnw install -DskipTests -f common/pom.xml && ./mvnw clean package -DskipTests -f hotel-service/hotel-service/pom.xml

FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app/hotel-service/hotel-service/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]