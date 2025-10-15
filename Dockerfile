FROM openjdk:21-slim

VOLUME /tmp

COPY target/mc-account-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8088

ENTRYPOINT ["java", "-jar", "app.jar"]