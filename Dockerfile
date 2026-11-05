FROM eclipse-temurin:21-jre

# Pull in the latest security patches
RUN apt-get update \
    && apt-get upgrade -y \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY target/vulnerable-app-1.0.0.jar app.jar

# Don't run as root
RUN useradd -r -u 1001 appuser
USER appuser

ENTRYPOINT ["java", "-jar", "/app/app.jar"]