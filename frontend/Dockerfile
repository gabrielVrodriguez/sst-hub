# syntax=docker/dockerfile:1
#
# SST Hub web console: static build served by nginx, which also proxies API calls to WildFly.
# Build context: ./frontend (docker compose sets it).

########## Stage 1: build ##########
FROM node:24-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY . .
RUN npm run build

########## Stage 2: serve ##########
FROM nginx:1.29-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
