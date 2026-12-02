FROM maven:3.9.11-eclipse-temurin-21-alpine AS build
WORKDIR /workspace
COPY backend/pom.xml backend/pom.xml
COPY backend/src backend/src
RUN mvn -B -f backend/pom.xml -DskipTests package && \
    cp backend/target/servibrief-api-*.jar /tmp/servibrief-api.jar

FROM eclipse-temurin:21-jre-alpine
ENV JAVA_OPTS="" \
    PORT=8080
RUN apk upgrade --no-cache && \
    addgroup -S servibrief && adduser -S servibrief -G servibrief
COPY --from=build --chown=servibrief:servibrief /tmp/servibrief-api.jar /opt/servibrief/app.jar
USER servibrief:servibrief
WORKDIR /opt/servibrief
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Dserver.port=${PORT} -jar /opt/servibrief/app.jar"]
