# Étape 1 : compilation Maven (multi-stage build)
ARG JAVA_VERSION=21
FROM maven:3.9-eclipse-temurin-${JAVA_VERSION} AS build
WORKDIR /app

# Dépendances d'abord pour profiter du cache Docker
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Code source ensuite (couche invalidée uniquement si le code change)
COPY src ./src
RUN mvn clean package -DskipTests -B

# Étape 2 : image finale légère (JRE Alpine)
FROM eclipse-temurin:${JAVA_VERSION}-jre-alpine

ARG APP_VERSION=1.0.0
LABEL org.opencontainers.image.title="itnetwork-backend" \
      org.opencontainers.image.description="API Spring Boot 3 — IT-Network (PFA 5DSIM)" \
      org.opencontainers.image.version="${APP_VERSION}" \
      org.opencontainers.image.source="https://github.com/Doha-Elgarouaz/R-seau_IT"

ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS=""

WORKDIR /app

# Utilisateur non root et dossier d'upload dans un seul RUN
RUN addgroup -S appgroup && adduser -S appuser -G appgroup \
    && mkdir -p /app/uploads/cv \
    && chown -R appuser:appgroup /app

COPY --from=build --chown=appuser:appgroup /app/target/*.jar app.jar

USER appuser
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health || exit 1

# Forme exec (JSON) pour une gestion propre des signaux (SIGTERM)
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
