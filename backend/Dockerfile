FROM node:22-alpine

WORKDIR /app
COPY package.json ./
COPY migrations ./migrations
COPY src ./src

ENV NODE_ENV=production
ENV PORT=8443
ENV HOST=0.0.0.0
ENV TARMS_DB_FILE=/data/tarms.db
ENV TARMS_BACKUP_DIR=/data/backups
ENV TARMS_LOG_LEVEL=info

VOLUME ["/data"]
EXPOSE 8443

USER node
CMD ["node", "src/server.js"]
