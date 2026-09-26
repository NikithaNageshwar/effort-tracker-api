# Build stage - compiles the app with Maven, cached separately from source
# so editing a .java file doesn't re-download every dependency.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN ./mvnw -q dependency:go-offline

COPY src src
RUN ./mvnw -q -DskipTests package

# Run stage - just the JDK and the built jar, not the whole Maven toolchain.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/effort-tracker-api-*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
