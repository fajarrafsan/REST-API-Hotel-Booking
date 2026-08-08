FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY pom.xml mvnw mvnw.cmd ./
COPY .mvn .mvn
COPY housekeeping-service housekeeping-service
COPY common common
RUN chmod +x mvnw && ./mvnw install -N -f pom.xml && ./mvnw install -DskipTests -f common/pom.xml && ./mvnw clean package -DskipTests -f housekeeping-service/pom.xml

FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app/housekeeping-service/target/ /app/
RUN mv /app/housekeeping-service-*.jar /app/app.jar && rm -f /app/housekeeping-service-*.jar.original
EXPOSE 8087
ENTRYPOINT ["java", "-jar", "app.jar"]
