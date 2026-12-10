FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN for attempt in 1 2 3 4 5; do \
    echo "Maven build attempt ${attempt}/5"; \
    mvn -B -DskipTests package && exit 0; \
    if [ "$attempt" -lt 5 ]; then \
        wait_time=$((attempt * 20)); \
        echo "Retrying in ${wait_time}s"; \
        sleep "$wait_time"; \
    fi; \
done; \
echo "Maven build failed after 5 attempts"; \
exit 1

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/target/meterflow-1.0.0.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
