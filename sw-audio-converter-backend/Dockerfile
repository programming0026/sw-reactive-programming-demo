# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
RUN --mount=type=bind,source=pom.xml,target=pom.xml,readonly \
    --mount=type=bind,source=src,target=src,readonly \
    --mount=type=cache,target=/root/.m2 \
    mvn -B -q dependency:go-offline && \
    mvn clean package -Dmaven.test.skip=true

# ---- Runtime stage ----
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 1001 --create-home spring \
    && mkdir -p /home/spring/.audio-converter \
    && chown -R spring /home/spring
COPY --from=build /workspace/target/*.jar app.jar
USER spring
ENV TZ=America/Mexico_City \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8888
HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=5 \
    CMD curl -fsS http://localhost:8888/api/management/health || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
