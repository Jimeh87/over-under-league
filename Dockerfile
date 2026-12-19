FROM eclipse-temurin:25-jre-alpine

RUN apk add --no-cache \
    chromium \
    chromium-chromedriver \
    nss \
    ca-certificates \
    && rm -rf /var/cache/apk/*

ENV CHROME_BIN=/usr/bin/chromium-browser
ENV CHROMEDRIVER_PATH=/usr/bin/chromedriver
# DigitalOcean App Platform runs containers under gVisor, which can't fork Chrome's processes
ENV CHROME_SINGLE_PROCESS=true

WORKDIR /app

ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
