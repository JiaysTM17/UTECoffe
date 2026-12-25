# ============================================================================
# Multi-stage Production Build (Maven + Java 21 JRE Exploded WAR)
# ============================================================================
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /build
COPY apps/backend/pom.xml apps/backend/settings.xml ./
RUN mvn -s settings.xml dependency:go-offline -B

COPY apps/backend/src ./src
RUN mvn -s settings.xml package -DskipTests -B && \
    mkdir -p /app/exploded && \
    cd /app/exploded && jar -xf /build/target/*.war

# ============================================================================
# Minimal Production JRE Runtime
# ============================================================================
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

# Non-root user for security
RUN groupadd -r utecoffe && useradd -r -g utecoffe utecoffe

COPY --from=builder /app/exploded /app/exploded
RUN mkdir -p /app/tomcat-work && chown -R utecoffe:utecoffe /app

USER utecoffe
WORKDIR /app/exploded

EXPOSE 10000 8080
ENV PORT=10000
ENV SPRING_PROFILES_ACTIVE=prod
ENV JAVA_OPTS="-XX:+UseSerialGC -Xms96m -Xmx224m -XX:MaxMetaspaceSize=144m -XX:ReservedCodeCacheSize=48m -Xss512k -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS org.springframework.boot.loader.launch.WarLauncher --server.port=${PORT:-10000} --server.address=0.0.0.0"]
