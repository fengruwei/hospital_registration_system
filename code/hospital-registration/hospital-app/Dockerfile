# 多阶段构建：先 Maven 打包，再运行
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY hospital-common/pom.xml hospital-common/
COPY hospital-auth/pom.xml hospital-auth/
COPY hospital-schedule/pom.xml hospital-schedule/
COPY hospital-registration/pom.xml hospital-registration/
COPY hospital-visit/pom.xml hospital-visit/
COPY hospital-message/pom.xml hospital-message/
COPY hospital-statistics/pom.xml hospital-statistics/
COPY hospital-app/pom.xml hospital-app/
# 先下载依赖（利用缓存）
RUN mvn -q -B dependency:go-offline || true
COPY . .
RUN mvn -q -B clean package -DskipTests

FROM eclipse-temurin:17-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app/hospital-app/target/hospital-app-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
