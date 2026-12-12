# FinanceTrack backend: Java 21, multi-stage container build.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml ./
COPY src ./src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system financetrack && useradd --system --gid financetrack financetrack
COPY --from=build --chown=financetrack:financetrack /workspace/target/*.jar app.jar
USER financetrack
EXPOSE 8080
ENTRYPOINT ["java", "-Duser.timezone=Asia/Kolkata", "-jar", "/app/app.jar"]
