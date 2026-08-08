FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY pom.xml mvnw mvnw.cmd ./
COPY .mvn .mvn
COPY room-service room-service
COPY common common
RUN chmod +x mvnw && ./mvnw install -N -f pom.xml && ./mvnw install -DskipTests -f common/pom.xml && ./mvnw clean package -DskipTests -f room-service/pom.xml

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/room-service/target/ /app/
RUN mv /app/room-service-*.jar /app/app.jar && rm -f /app/room-service-*.jar.original
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
