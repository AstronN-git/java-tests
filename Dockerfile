FROM eclipse-temurin:21-jdk AS java-build
WORKDIR /workspace
COPY gradlew settings.gradle ./
COPY gradle/ gradle/
COPY api/ api/
COPY backend/ backend/
RUN ./gradlew --no-daemon :backend:bootJar :backend:generateFrontendApi

FROM eclipse-temurin:21-jre-alpine AS backend
WORKDIR /app
COPY --from=java-build /workspace/backend/build/libs/test-service.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]

FROM node:22-bookworm-slim AS frontend-build
WORKDIR /app
ENV NEXT_TELEMETRY_DISABLED=1
COPY frontend/package.json ./
RUN npm install --no-audit --no-fund
COPY frontend/ ./
COPY --from=java-build /workspace/frontend/src/generated/ src/generated/
RUN npm run build

FROM node:22-bookworm-slim AS frontend
WORKDIR /app
ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1 HOSTNAME=0.0.0.0
COPY --from=frontend-build --chown=node:node /app/.next/standalone/ ./
COPY --from=frontend-build --chown=node:node /app/.next/static/ .next/static/
USER node
EXPOSE 3000
CMD ["node", "server.js"]
