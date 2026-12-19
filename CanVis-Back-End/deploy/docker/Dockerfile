# Build from the repository root:
#   docker build -f deploy/docker/Dockerfile \
#     --build-arg JAR_FILE=canvis-service/canvis-service-core/target/canvis-service-core.jar .
# Override for air-gapped environments that mirror a JDK instead of a JRE:
#   docker build --build-arg BASE_IMAGE=your-registry/jdk:17 ...
ARG BASE_IMAGE=framework/jdk:17.0
FROM ${BASE_IMAGE}

ARG JAR_FILE
WORKDIR /app

# Some base images (e.g. hardened JDK images) default to a non-root user.
USER root
RUN groupadd -r canvis && useradd -r -g canvis canvis
COPY ${JAR_FILE} /app/app.jar
RUN chown -R canvis:canvis /app

USER canvis
EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -Duser.timezone=UTC"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
