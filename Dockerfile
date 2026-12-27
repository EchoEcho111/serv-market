# ==============================================================================
# Stage 1: Build Vue 3 + TypeScript + Vite frontend
# ==============================================================================
FROM node:22-slim AS frontend-builder
WORKDIR /workspace/frontend

RUN npm install -g pnpm@12
COPY frontend/package.json frontend/pnpm-lock.yaml frontend/pnpm-workspace.yaml ./
RUN pnpm install --frozen-lockfile

COPY frontend/ ./
RUN pnpm build

# ==============================================================================
# Stage 2: Build Spring Boot 3.5 + Java 21 fat JAR with embedded SPA static assets
# ==============================================================================
FROM maven:3.9.9-eclipse-temurin-21 AS backend-builder
WORKDIR /workspace/backend

COPY backend/pom.xml ./
RUN mvn dependency:go-offline -B

COPY backend/src ./src
COPY --from=frontend-builder /workspace/frontend/dist ./src/main/resources/static
RUN mvn -DskipTests package -B

# ==============================================================================
# Stage 3: Minimal JRE 21 runtime tuned for 512MB cloud containers (Render Free)
# ==============================================================================
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

RUN apk add --no-cache tzdata \
    && mkdir -p /app/uploads/member1 /app/uploads/sales /app/uploads/contracts /app/uploads/member4

COPY --from=backend-builder /workspace/backend/target/serv-market-backend-*.jar /app/app.jar

ENV TZ=Asia/Shanghai \
    PORT=10000 \
    SPRING_PROFILES_ACTIVE=cloud \
    JAVA_OPTS="-Xms96m -Xmx256m -XX:MaxMetaspaceSize=112m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Dspring.jmx.enabled=false -Djava.security.egd=file:/dev/./urandom"

EXPOSE 10000

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Dserver.port=${PORT:-10000} -jar /app/app.jar"]
