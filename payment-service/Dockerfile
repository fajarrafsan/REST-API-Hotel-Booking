FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY pom.xml mvnw mvnw.cmd ./
COPY .mvn .mvn
COPY payment-service payment-service
COPY common common
RUN chmod +x mvnw && ./mvnw install -N -f pom.xml && ./mvnw install -DskipTests -f common/pom.xml && ./mvnw clean package -DskipTests -f payment-service/pom.xml

FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app/payment-service/target/ /app/
RUN mv /app/payment-service-*.jar /app/app.jar && rm -f /app/payment-service-*.jar.original
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]