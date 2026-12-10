FROM node:24-bookworm-slim AS frontend
WORKDIR /workspace/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/angular.json frontend/tsconfig.json ./
COPY frontend/src ./src
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace/infrastructure/api-gateway
COPY infrastructure/api-gateway/pom.xml .
COPY infrastructure/api-gateway/src ./src
COPY --from=frontend /workspace/frontend/dist /workspace/frontend/dist
RUN mvn --batch-mode -Pangular-ui package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/infrastructure/api-gateway/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
