FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
ARG API_BASE_URL
RUN test -n "$API_BASE_URL" \
    && sed -i "s|https://2upg0h5xhh.execute-api.us-east-1.amazonaws.com/api|$API_BASE_URL|g" src/environments/environment.ts \
    && npm run build

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/rutaexpress-app/browser /usr/share/nginx/html
EXPOSE 80
