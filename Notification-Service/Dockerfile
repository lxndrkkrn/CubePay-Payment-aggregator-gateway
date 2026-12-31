FROM gradle:9.0.0-jdk21 AS build
WORKDIR /app
COPY . .
RUN gradle :Notification-Service:bootJar -x test

# Этап 2: Запуск готового приложения
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Копируем собранный jar-файл
COPY --from=build /app/Notification-Service/build/libs/*.jar app.jar

EXPOSE 8083

ENTRYPOINT ["java", "-jar", "app.jar"]