# Build the jar first:  mvn -DskipTests package
# Then build the image:  docker build -t spoton .
# Run:                   docker run -p 8080:8080 -e DB_URL=... -e DB_USERNAME=... -e DB_PASSWORD=... spoton
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/SpotOn-Intial.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
