# Étape 1 : build React + TypeScript + Vite (multi-stage build)
ARG NODE_VERSION=20-alpine
ARG NGINX_VERSION=1.27-alpine

FROM node:${NODE_VERSION} AS build
WORKDIR /app

# Dépendances d'abord (cache optimal)
COPY package*.json ./
RUN npm ci

# Code source ensuite
COPY . .
RUN npm run build

# Étape 2 : serveur web Nginx léger
FROM nginx:${NGINX_VERSION}

ARG APP_VERSION=1.0.0
LABEL org.opencontainers.image.title="itnetwork-frontend" \
      org.opencontainers.image.description="Interface React + TypeScript — IT-Network (PFA 5DSIM)" \
      org.opencontainers.image.version="${APP_VERSION}" \
      org.opencontainers.image.source="https://github.com/Doha-Elgarouaz/R-seau_IT"

COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
    CMD wget -qO- http://localhost:80/ || exit 1

# Forme exec (JSON)
CMD ["nginx", "-g", "daemon off;"]
