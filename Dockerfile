# Multi-stage build for the WukongMarket server (multi-module Maven project).
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Resolve dependencies first for better layer caching.
COPY pom.xml .
COPY wukong-plugin-contract/pom.xml wukong-plugin-contract/
COPY wukong-market-server/pom.xml wukong-market-server/
RUN mvn -q -B -ntp dependency:go-offline || true

# Build.
COPY wukong-plugin-contract/src wukong-plugin-contract/src
COPY wukong-market-server/src wukong-market-server/src
RUN mvn -q -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
COPY --from=build /workspace/wukong-market-server/target/wukong-market-server.jar app.jar
EXPOSE 8080
# Signing keys and storage creds are supplied via env / mounted secrets — never baked into the image.
ENTRYPOINT ["java", "-jar", "app.jar"]
