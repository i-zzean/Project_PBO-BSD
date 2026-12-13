
# Stage 1: Build aplikasi
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Salin konfigurasi Maven
COPY pom.xml .

# Download dependency
RUN mvn dependency:go-offline

# Salin source code
COPY src ./src

# Build aplikasi Spring Boot
RUN mvn clean package -DskipTests

# Stage 2: Jalankan aplikasi
FROM eclipse-temurin:21-jre

WORKDIR /app

# Salin hasil build dari stage pertama
COPY --from=build /app/target/*.jar app.jar

# Port aplikasi
EXPOSE 8080

# Jalankan Spring Boot
ENTRYPOINT ["java", "-jar", "app.jar"]
