# Build the image (Maven and Java 17 run inside Docker, no local build needed):
#   docker build -t spoton .
# Run:
#   docker run -p 8080:8080 -e DB_URL=... -e DB_USERNAME=... -e DB_PASSWORD=... spoton

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q clean package -DskipTests

FROM eclipse-temurin:17-jre
RUN useradd --system --create-home --uid 10001 spoton
WORKDIR /app
COPY --from=build /build/target/spoton.jar app.jar
USER spoton
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
