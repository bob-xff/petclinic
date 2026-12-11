FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /build

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw package -DskipTests -B

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S petclinic && adduser -S petclinic -G petclinic
COPY --from=builder /build/target/petclinic-server-*.jar /app/app.jar
RUN mkdir -p /app/uploads && chown -R petclinic:petclinic /app

USER petclinic
EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-Djava.security.egd=file:/dev/urandom", "-jar", "/app/app.jar"]
