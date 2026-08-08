FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY pom.xml mvnw mvnw.cmd ./
COPY .mvn .mvn
COPY notification-service notification-service
COPY common common
RUN chmod +x mvnw && ./mvnw install -N -f pom.xml && ./mvnw install -DskipTests -f common/pom.xml && ./mvnw clean package -DskipTests -f notification-service/pom.xml

FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app/notification-service/target/ /app/
RUN mv /app/notification-service-*.jar /app/app.jar && rm -f /app/notification-service-*.jar.original
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "app.jar"]
