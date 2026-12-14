# ==========================================
# STAGE 1 : Compiler le code Java avec Maven
# ==========================================
FROM maven:3.9.6-eclipse-temurin-17 AS builder

WORKDIR /app

# Copier pom.xml en premier → Docker met les dépendances en cache
# Si pom.xml ne change pas, cette étape est sautée les fois suivantes
COPY pom.xml .
RUN mvn dependency:go-offline -q

# Copier le code source et compiler
COPY src ./src
RUN mvn clean package -DskipTests -q

# ==========================================
# STAGE 2 : Image finale légère (sans Maven)
# ==========================================
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Créer un utilisateur non-root pour la sécurité
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copier seulement le JAR depuis l'étape de build
COPY --from=builder /app/target/agridistrib-1.0.0-SNAPSHOT.jar app.jar

RUN chown appuser:appgroup app.jar
USER appuser

# Port que Spring Boot utilise
EXPOSE 8080

# Vérification automatique que le backend est vivant
HEALTHCHECK --interval=30s --timeout=10s --start-period=90s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1

# Lancer le JAR
ENTRYPOINT ["java", "-Xms256m", "-Xmx512m", "-XX:+UseContainerSupport", "-jar", "app.jar"]
