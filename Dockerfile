# Keep the container on the same Amazon Corretto patch release as .sdkmanrc.
ARG JAVA_VERSION=11.0.33
FROM amazoncorretto:${JAVA_VERSION} AS build
WORKDIR /workspace
COPY pom.xml mvnw ./
COPY .mvn .mvn
COPY src src
RUN chmod +x mvnw && ./mvnw -B -DskipTests package

FROM amazoncorretto:${JAVA_VERSION}
WORKDIR /app
COPY --from=build /workspace/target/pokeapi-reactor-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
