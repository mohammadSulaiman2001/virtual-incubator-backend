FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN groupadd --system vis && useradd --system --gid vis vis \
    && mkdir -p /app/uploads && chown -R vis:vis /app
COPY --from=build /workspace/target/virtual-incubator-1.0.0.jar /app/app.jar
USER vis
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
