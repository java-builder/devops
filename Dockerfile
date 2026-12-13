# STAGE 1: Build ứng dụng với Maven + JDK 25
FROM maven:3.9-eclipse-temurin-25-alpine AS builder
WORKDIR /app

# 1. Copy pom.xml trước và tải sẵn thư viện để tận dụng Docker Layer Cache
COPY pom.xml .
RUN mvn dependency:go-offline -B

# 2. Copy mã nguồn và tiến hành build file .jar
COPY src src
RUN mvn clean package -DskipTests

# STAGE 2: Chạy ứng dụng với JRE 25 gọn nhẹ
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

# Tạo user non-root để tăng bảo mật khi chạy container
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copy duy nhất file .jar từ Stage 1 sang
COPY --from=builder /app/target/*.jar app.jar
RUN chown appuser:appgroup app.jar

USER appuser

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]