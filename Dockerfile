FROM eclipse-temurin:21

USER root
RUN apt-get update \
&& apt-get install -y --no-install-recommends --only-upgrade \
libc6 libc-bin locales libc-gconv-modules-extra \
&& rm -rf /var/lib/apt/lists/* \
&& rm -f /usr/bin/pebble

WORKDIR /app
COPY target/vulnerable-app-1.0.0.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
