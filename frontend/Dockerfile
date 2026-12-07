FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build
FROM nginx:alpine
# Remove the base image's default server config so it does not shadow our
# nginx.conf (both listen on :80; default.conf would otherwise win for the
# "localhost" Host and drop /api/* to 404).
RUN rm -f /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf.template /etc/nginx/templates/nginx.conf.template
