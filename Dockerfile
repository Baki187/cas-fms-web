# 1. Frontend derleme (çıktı: /app/backend/src/main/resources/static, bkz. vite.config.ts)
FROM node:20-slim AS frontend
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# 2. Backend jar'ı. Testler burada atlanır; pipeline'da koşuyor.
FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /app/backend
COPY backend/pom.xml ./
COPY backend/src ./src
COPY --from=frontend /app/backend/src/main/resources/static ./src/main/resources/static
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -Dmaven.test.skip=true

# 3. Çalıştırma: yalnızca JRE, root olmayan kullanıcı
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
# Uygulama yerel saat (LocalDateTime) kullanır; container varsayılanı UTC 3 saat geri kalır
ENV TZ=Europe/Istanbul
RUN adduser -S -D -H casfms
COPY --from=backend /app/backend/target/*.jar app.jar
USER casfms
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=5 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/api/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
