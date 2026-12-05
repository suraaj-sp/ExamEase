FROM eclipse-temurin:17-jdk-alpine AS build

WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw
COPY src src
COPY sample-data sample-data
RUN ./mvnw -B package

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app
RUN addgroup -S examease && adduser -S examease -G examease \
    && mkdir -p /app/data \
    && chown -R examease:examease /app
COPY --from=build --chown=examease:examease \
    /workspace/target/examease-0.0.1-SNAPSHOT.jar /app/app.jar
ENV PORT=8080
ENV DATA_DIR=/app/data
EXPOSE 8080
USER examease
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
