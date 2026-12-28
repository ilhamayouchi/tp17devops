FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY target/user-service-0.0.1-SNAPSHOT.jar app.jar
USER 10001
EXPOSE 8081
ENTRYPOINT ["java","-jar","app.jar"]
ARG VERSION=1.0
ENV APP_VERSION=${VERSION}
